package com.example.data.notifications

import android.content.Context

object SalawatPrefs {
    private const val PREFS = "tarteeli_salawat"

    val PHRASES = listOf(
        "اللهم صلِّ وسلِّم على نبينا محمد ﷺ",
        "صلِّ على محمد ﷺ",
        "اللهم صلِّ على محمد وعلى آل محمد",
        "صلى الله عليه وسلم",
        "اللهم صلِّ وسلم وبارك على سيدنا محمد",
        "من صلى عليّ صلاةً صلى الله عليه بها عشرًا"
    )
    /** نصوص تُعرض في متن الإشعار بالتناوب: أحاديث وصيغ صلاة صحيحة مع المصدر */
    val RICH = listOf(
        "اللهم صلِّ على محمد وعلى آل محمد، كما صليت على إبراهيم وعلى آل إبراهيم، إنك حميد مجيد. اللهم بارك على محمد وعلى آل محمد، كما باركت على إبراهيم وعلى آل إبراهيم، إنك حميد مجيد. (الصلاة الإبراهيمية، رواه البخاري ومسلم)",
        "قال رسول الله ﷺ: «من صلى عليَّ صلاةً صلى الله عليه بها عشرًا». (رواه مسلم)",
        "قال الله تعالى: ﴿إِنَّ اللَّهَ وَمَلَائِكَتَهُ يُصَلُّونَ عَلَى النَّبِيِّ يَا أَيُّهَا الَّذِينَ آمَنُوا صَلُّوا عَلَيْهِ وَسَلِّمُوا تَسْلِيمًا﴾ [الأحزاب: 56]",
        "قال رسول الله ﷺ: «أولى الناس بي يوم القيامة أكثرهم عليَّ صلاة». (رواه الترمذي)",
        "قال رسول الله ﷺ: «البخيل من ذُكرتُ عنده فلم يصلِّ عليَّ». (رواه الترمذي)",
        "قال أُبيّ بن كعب: يا رسول الله، أجعل لك صلاتي كلها؟ قال: «إذًا تُكفى همَّك ويُغفر لك ذنبك». (رواه الترمذي)",
        "قال رسول الله ﷺ: «ما من أحد يسلّم عليَّ إلا ردَّ الله عليَّ روحي حتى أردَّ عليه السلام». (رواه أبو داود)",
        "قال رسول الله ﷺ: «إن لله ملائكة سيّاحين في الأرض يبلّغوني من أمتي السلام». (رواه النسائي وأحمد)",
        "قال رسول الله ﷺ: «إن من أفضل أيامكم يوم الجمعة... فأكثروا عليَّ من الصلاة فيه». (رواه أبو داود)"
    )
    val INTERVALS = listOf(1, 2, 5, 10, 15, 30, 60, 120)
    const val SOUND_DEFAULT = 0
    const val SOUND_VIBRATE = 1
    const val SOUND_SILENT = 2

    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun resetDefaults(c: Context) = p(c).edit().clear().apply()

    fun showNotification(c: Context) = p(c).getBoolean("show_notif", false)
    fun setShowNotification(c: Context, v: Boolean) = p(c).edit().putBoolean("show_notif", v).apply()

    fun isEnabled(c: Context) = p(c).getBoolean("enabled", false)
    fun setEnabled(c: Context, v: Boolean) = p(c).edit().putBoolean("enabled", v).apply()

    fun intervalMinutes(c: Context) = p(c).getInt("interval", 30)
    fun setIntervalMinutes(c: Context, v: Int) = p(c).edit().putInt("interval", v).apply()

    fun quietEnabled(c: Context) = p(c).getBoolean("quiet", true)
    fun setQuietEnabled(c: Context, v: Boolean) = p(c).edit().putBoolean("quiet", v).apply()
    fun quietStartHour(c: Context) = p(c).getInt("quiet_start", 23)
    fun setQuietStartHour(c: Context, v: Int) = p(c).edit().putInt("quiet_start", ((v % 24) + 24) % 24).apply()
    fun quietEndHour(c: Context) = p(c).getInt("quiet_end", 5)
    fun setQuietEndHour(c: Context, v: Int) = p(c).edit().putInt("quiet_end", ((v % 24) + 24) % 24).apply()

    /** الموعد التالي المطلق (بالميلي ثانية). بيتخزن مرة وما بيتحسبش من "دلوقتي" تاني. */
    fun nextAt(c: Context): Long = p(c).getLong("next_at", 0L)
    fun setNextAt(c: Context, v: Long) = p(c).edit().putLong("next_at", v).apply()
    fun clearNextAt(c: Context) = p(c).edit().remove("next_at").apply()

    /** عدد مرات الدوس على ميدالية الصلاة على النبي (للعداد تحت الزر). */
    fun medallionTaps(c: Context) = p(c).getInt("medallion_taps", 0)
    fun addMedallionTap(c: Context) = p(c).edit().putInt("medallion_taps", medallionTaps(c) + 1).apply()
    fun resetMedallionTaps(c: Context) = p(c).edit().putInt("medallion_taps", 0).apply()

    fun soundMode(c: Context) = p(c).getInt("sound", SOUND_DEFAULT)
    fun setSoundMode(c: Context, v: Int) = p(c).edit().putInt("sound", v).apply()

    /** التسجيل المختار: "random" أو "builtin:<index>" أو "file:<key>" */
    const val CLIP_RANDOM = "random"
    fun clipId(c: Context) = p(c).getString("clip", CLIP_RANDOM) ?: CLIP_RANDOM
    fun setClipId(c: Context, v: String) = p(c).edit().putString("clip", v).apply()

    /** indexes of the phrases the user selected (at least one) */
    fun selectedPhrases(c: Context): Set<Int> {
        val s = p(c).getString("phrases", null) ?: return PHRASES.indices.toSet()
        val set = s.split(",").mapNotNull { it.toIntOrNull() }.filter { it in PHRASES.indices }.toSet()
        return if (set.isEmpty()) setOf(0) else set
    }
    fun setSelectedPhrases(c: Context, v: Set<Int>) =
        p(c).edit().putString("phrases", (if (v.isEmpty()) setOf(0) else v).joinToString(",")).apply()
}
