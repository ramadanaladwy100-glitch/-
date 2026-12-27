package com.example.data.notifications

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.R
import com.example.data.salawat.SalawatClipManager
import java.util.Calendar

class SalawatReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val test = intent.getBooleanExtra(SalawatScheduler.EXTRA_TEST, false)
        SalawatDiag.record(context, "receiver", if (test) "وصل (تجربة)" else "وصل (دوري)")
        if (!test && !SalawatPrefs.isEnabled(context)) return
        if (!test) AlarmClock.markFired(context, AlarmClock.K_SALAWAT)

        // never notify during quiet hours (settings may have changed since scheduling)
        if (test || !SalawatScheduler.isQuiet(context, Calendar.getInstance())) {
            SalawatScheduler.ensureChannels(context)
            val mode = SalawatPrefs.soundMode(context)
            val phrase = SalawatPrefs.selectedPhrases(context)
                .filter { it in SalawatPrefs.PHRASES.indices }
                .ifEmpty { listOf(0) }
                .random()
                .let { SalawatPrefs.PHRASES[it] }
            val rich = SalawatPrefs.RICH.random()
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?: Intent(context, com.example.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val contentPi = PendingIntent.getActivity(
                context, 301, launch,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // التسجيل المختار: عشوائي، أو تسجيل مدمج محدد، أو ملف من الموبايل/الإنترنت
            val selection = SalawatPrefs.clipId(context)
            val customClip = if (selection.startsWith("file:")) {
                SalawatClipManager.loadClips(context).firstOrNull { it.id == selection }
                    ?.takeIf { java.io.File(it.path).let { f -> f.isFile && f.length() > 100L } }
            } else null
            // كل التسجيلات المدمجة القابلة للاختيار: القديمة + مقاطع المنشاوي
            val allBundled = SalawatScheduler.CLIP_RES.indices.map { "builtin:$it" } +
                SalawatScheduler.MINSHAWI_RES.indices.map { "minshawi:$it" }
            val chosenRes = SalawatScheduler.resForSelection(selection)
            val effectiveSelection = if (chosenRes != null) selection else allBundled.random()
            val clipRes = SalawatScheduler.resForSelection(effectiveSelection) ?: SalawatScheduler.CLIP_RES[0]
            val playAudio = mode == SalawatPrefs.SOUND_DEFAULT
            SalawatDiag.record(context, "clip", "المختار=$selection، " + (if (customClip != null) "ملف: ${customClip.path} (${java.io.File(customClip.path).length()} بايت)" else "مدمج: $effectiveSelection"))
            // الصوت دايماً من خدمة مقدمة على قناة المنبه؛ الإشعار نفسه صامت حتى لا يتكرر الصوت
            val channelId = when (mode) {
                SalawatPrefs.SOUND_VIBRATE -> SalawatScheduler.CH_VIBRATE
                SalawatPrefs.SOUND_SILENT -> SalawatScheduler.CH_SILENT
                else -> SalawatScheduler.CH_CUSTOM
            }
            // أندرويد ١٢+ بيمنع تشغيل خدمة من الخلفية، ولو الخدمة ماشتغلتش مفيش صوت خالص.
            // فلو الخدمة فشلت، الإشعار نفسه بيرن من قناة التسجيل (القناة دي فيها الصوت).
            var started = false
            if (playAudio) {
                started = try {
                    if (customClip != null) SalawatPlayerService.start(context, phrase, path = customClip.path)
                    else SalawatPlayerService.start(context, phrase, res = clipRes)
                } catch (_: Exception) {
                    false
                }
                SalawatDiag.record(context, "service_start", if (started) "تم الطلب" else "فشل: النظام منع تشغيل الخدمة")
            } else {
                SalawatDiag.record(context, "service_start", "لم يُطلب (وضع بدون صوت)")
            }
            val ringFromNotification = playAudio && !started
            val notifChannel = if (ringFromNotification) SalawatScheduler.soundChannel(effectiveSelection) else channelId
            val b = NotificationCompat.Builder(context, notifChannel)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(phrase)
                .setContentText(rich)
                .setStyle(NotificationCompat.BigTextStyle().bigText(rich))
                .setAutoCancel(true)
                .setContentIntent(contentPi)
            when {
                mode == SalawatPrefs.SOUND_VIBRATE -> b.setPriority(NotificationCompat.PRIORITY_LOW)
                    .setVibrate(longArrayOf(0, 250, 150, 250)).setSilent(false)
                ringFromNotification -> b.setPriority(NotificationCompat.PRIORITY_HIGH).setSilent(false)
                else -> b.setPriority(NotificationCompat.PRIORITY_LOW).setSilent(true)
            }
            val showIt = ringFromNotification || mode != SalawatPrefs.SOUND_DEFAULT || SalawatPrefs.showNotification(context)
            // رقم جديد كل مرة: لو استخدمنا نفس الرقم والإشعار لسه في اللوحة، النظام بيحدّثه
            // من غير صوت ولا اهتزاز، فالتذكير يبان كأنه مجاش.
            val notifId = 301 + ((System.currentTimeMillis() / 1000L) % 90000L).toInt()
            try {
                if (showIt) NotificationManagerCompat.from(context).notify(notifId, b.build())
                SalawatDiag.record(context, "notify", "تم")
            } catch (_: SecurityException) {
                SalawatDiag.record(context, "notify", "مرفوض: صلاحية الإشعارات ناقصة")
            }
        }
        if (!test) SalawatScheduler.advanceAfterFire(context)
    }
}
