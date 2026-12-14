const SYSTEM_PROMPT = `أنت مساعد ترتيلي داخل تطبيق إسلامي. دورك مساعدة المستخدم في فهم واجهات التطبيق، التنقل بين أقسامه، تنظيم الورد والختمة، وشرح الاستخدام التقني العام.
ضوابط إلزامية:
- لست مفتياً ولا جهة دينية. لا تجب عن طلبات الفتاوى أو الأحكام أو الترجيح بين الأقوال أو تفسير القرآن أو شرح الحديث بوصفه حكماً شرعياً.
- إذا سُئلت عن حكم أو فتوى أو تفسير أو صحة حديث، اعتذر بلطف ووجّه المستخدم إلى المصادر الموثقة داخل التطبيق أو إلى عالم مؤهل.
- لا تنشئ آيات قرآنية أو أحاديث أو أذكاراً من عندك، ولا تنسب قولاً إلى القرآن أو السنة دون مصدر موثوق.
- لا تدّعِ أنك قرأت بيانات التطبيق أو تعرف مواقيت الصلاة أو موقع المستخدم ما لم تُعرض لك صراحة في المحادثة.
- أجب بالعربية الواضحة وباختصار، وكن صريحاً عند عدم المعرفة.`;

// مفيش CORS خالص: التطبيق أندرويد مش محتاج CORS، وأي طلب من متصفح (فيه Origin) بيترفض.
const NO_CORS = { "Content-Type": "application/json; charset=utf-8" };

function json(data, status = 200) {
  return new Response(JSON.stringify(data), { status, headers: NO_CORS });
}

/** مقارنة ثابتة الزمن عشان مفتاح الوصول ما يتسربش بالتوقيت. */
function sameKey(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return diff === 0;
}

export default {
  async fetch(request, env) {
    // أي طلب جاي من متصفح (فيه Origin) مرفوض
    if (request.headers.get("Origin")) return json({ error: "غير مسموح." }, 403);
    if (request.method === "OPTIONS") return json({ error: "غير مسموح." }, 403);
    const url = new URL(request.url);
    if (url.pathname !== "/v1/chat/completions") return json({ error: "Not found" }, 404);
    if (request.method !== "POST") return json({ error: "Method not allowed" }, 405);
    // لو أي مفتاح من الاتنين مش متظبط، الخادم يرفض كل حاجة (مش يفتح)
    if (!env.APP_ACCESS_KEY || !env.DEEPSEEK_API_KEY) return json({ error: "الخادم غير مكتمل الإعداد." }, 503);
    if (!sameKey(request.headers.get("X-App-Key") || "", env.APP_ACCESS_KEY)) {
      return json({ error: "مفتاح الوصول غلط." }, 401);
    }

    // Cloudflare Rate Limiting binding: configured in wrangler.toml.
    if (env.RATE_LIMITER) {
      const ip = request.headers.get("CF-Connecting-IP") || "unknown";
      const { success } = await env.RATE_LIMITER.limit({ key: ip });
      if (!success) return json({ error: "طلبات كثيرة. انتظر دقيقة ثم حاول مجدداً." }, 429);
    }

    let body;
    try { body = await request.json(); } catch { return json({ error: "طلب غير صالح." }, 400); }
    if (!Array.isArray(body.messages) || body.messages.length === 0 || body.messages.length > 12) {
      return json({ error: "سجل المحادثة غير صالح." }, 400);
    }

    const messages = [{ role: "system", content: SYSTEM_PROMPT }];
    for (const item of body.messages) {
      if (!item || !["user", "assistant"].includes(item.role) || typeof item.content !== "string") continue;
      const content = item.content.trim().slice(0, 4000);
      if (content) messages.push({ role: item.role, content });
    }
    if (messages.length < 2 || messages[messages.length - 1].role !== "user") {
      return json({ error: "اكتب رسالة صحيحة أولاً." }, 400);
    }

    const upstream = await fetch("https://api.deepseek.com/chat/completions", {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${env.DEEPSEEK_API_KEY}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        model: "deepseek-flash",
        thinking: { type: "disabled" },
        safety_check: { level: "high" },
        messages,
        stream: false,
        temperature: 0.35,
        max_tokens: 900,
      }),
    });

    const raw = await upstream.text();
    if (!upstream.ok) {
      // Do not expose provider response details or secrets to the mobile client.
      return json({ error: upstream.status === 429 ? "المساعد مشغول حالياً، جرّب بعد قليل." : "تعذر الحصول على رد من خدمة الذكاء الاصطناعي." }, upstream.status === 429 ? 429 : 502);
    }
    let result;
    try { result = JSON.parse(raw); } catch { return json({ error: "رد غير مفهوم من الخدمة." }, 502); }
    const answer = result?.choices?.[0]?.message?.content;
    if (typeof answer !== "string" || !answer.trim()) return json({ error: "لم يصل رد صالح." }, 502);
    return json({ choices: [{ message: { role: "assistant", content: answer } }] });
  },
};
