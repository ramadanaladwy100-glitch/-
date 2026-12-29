package com.example.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.example.R

/**
 * الخطوط المضمّنة في التطبيق. كلها برخصة SIL Open Font License (OFL) من مشروع Google Fonts،
 * ومسموح تحزمها وتنشرها جوه التطبيق مجانًا.
 */
data class AppFont(
    val id: String,
    val label: String,
    val family: FontFamily?,
    /** مناسب لنص المصحف؟ (خطوط العناوين زي الكوفي والرقعة لأ) */
    val forMushaf: Boolean,
    val license: String = "SIL Open Font License 1.1"
)

val AppFontList: List<AppFont> = listOf(
    AppFont("system", "خط النظام (الافتراضي)", null, true, "خط النظام في الموبايل"),
    AppFont(
        "kfgqpc",
        "مجمع الملك فهد — حفص عثماني",
        FontFamily(Font(R.font.kfgqpc_hafs)),
        true,
        "مجمع الملك فهد لطباعة المصحف الشريف — مسموح بالاستخدام والتوزيع مجانًا"
    ),
    AppFont("amiri", "أميري — نسخ كلاسيكي", FontFamily(Font(R.font.amiri)), true),
    AppFont("scheherazade", "شهرزاد — قريب من مصحف المدينة", FontFamily(Font(R.font.scheherazade_new)), true),
    AppFont("noto_naskh", "نوتو نسخ — واضح للقراءة الطويلة", FontFamily(Font(R.font.noto_naskh)), true),
    AppFont("cairo", "القاهرة — حديث وواضح", FontFamily(Font(R.font.cairo)), false),
    AppFont("reem_kufi", "ريم كوفي — للعناوين", FontFamily(Font(R.font.reem_kufi)), false),
    AppFont("aref_ruqaa", "عارف رقعة — للعناوين", FontFamily(Font(R.font.aref_ruqaa)), false)
)

fun fontById(id: String?): AppFont = AppFontList.firstOrNull { it.id == id } ?: AppFontList.first()

/** خط نص المصحف، بيتغيّر من شاشة الخطوط */
val LocalQuranFont = compositionLocalOf<FontFamily> { FontFamily.Serif }

/** خط مصحف مجمع الملك فهد (حفص عثماني) — بيستخدمه وضع التلفزيون لعرض الآيات */
val KfgqpcHafsFont = FontFamily(Font(R.font.kfgqpc_hafs))

/** خطوط هوية ترتيلي الأصلية (محمّلة محلياً بالكامل بدون إنترنت) */
val TarteelyUiFont = FontFamily(Font(R.font.cairo))
val TarteelySerifFont = FontFamily(Font(R.font.amiri))
val TarteelyDisplayFont = FontFamily(Font(R.font.reem_kufi))
