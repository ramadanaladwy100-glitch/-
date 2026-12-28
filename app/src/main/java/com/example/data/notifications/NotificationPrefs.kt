package com.example.data.notifications

import android.content.Context

object NotificationPrefs {
    private const val PREFS = "tarteeli_notifications"
    fun prayerEnabled(c: Context, index: Int) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("prayer_$index", true)
    fun setPrayerEnabled(c: Context, index: Int, enabled: Boolean) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("prayer_$index", enabled).apply()
    const val FAJR_INDEX = 0
    private const val FAJR_ONLY_VOICE = "tobar"
    private const val DEFAULT_VOICE = "egypt"
    private fun savedVoice(c: Context) = prefs(c).getString("adhan_voice", DEFAULT_VOICE) ?: DEFAULT_VOICE
    fun voice(c: Context) = savedVoice(c).let { if (it == FAJR_ONLY_VOICE) DEFAULT_VOICE else it }
    fun setVoice(c: Context, id: String) {
        if (id != FAJR_ONLY_VOICE) prefs(c).edit().putString("adhan_voice", id).apply()
    }
    val voices = listOf("custom" to "أذان مخصص", "egypt" to "الأذان المصري", FAJR_ONLY_VOICE to "نصر الدين طوبار (الفجر فقط)", "refaat" to "محمد رفعت", "minshawi" to "محمد صديق المنشاوي", "abdulbasit" to "عبد الباسط عبد الصمد", "alafasy" to "مشاري راشد العفاسي", "makkah" to "أذان الحرم المكي", "madinah" to "أذان المسجد النبوي", "alimulla" to "علي أحمد ملا (الحرم المكي)")
    fun rawForVoice(id: String): Int = when(id) {
        "tobar" -> com.example.R.raw.adhan_tobar
        "refaat" -> com.example.R.raw.adhan_refaat
        "minshawi" -> com.example.R.raw.adhan_minshawi
        "abdulbasit" -> com.example.R.raw.adhan_abdulbasit
        "alafasy" -> com.example.R.raw.adhan_alafasy
        "makkah" -> com.example.R.raw.adhan_makkah
        "madinah" -> com.example.R.raw.adhan_madinah
        "alimulla" -> com.example.R.raw.adhan_alimulla
        else -> com.example.R.raw.adhan_egypt
    }
    /** الأذان المخصص المدمج موجود فقط في نسخة التطوير (src/debug)، لا يُشحن في النسخة العامة */
    fun hasBuiltInCustom(c: Context) = c.resources.getIdentifier("adhan_custom", "raw", c.packageName) != 0

    fun availableVoices(c: Context) = voices.filter { it.first != "custom" || hasBuiltInCustom(c) }
    fun selectableVoices(c: Context, prayerIndex: Int = -1) =
        availableVoices(c).filter { canUseForPrayer(it.first, prayerIndex) }

    private fun canUseForPrayer(id: String, idx: Int) = id != FAJR_ONLY_VOICE || idx == FAJR_INDEX

    fun rawForVoice(c: Context, id: String): Int =
        if (id == "custom") c.resources.getIdentifier("adhan_custom", "raw", c.packageName) else rawForVoice(id)

    fun soundUri(c: Context, id: String = voice(c)): android.net.Uri = android.net.Uri.parse("android.resource://${c.packageName}/raw/adhan_${if (id == "egypt") "egypt" else id}")
    fun voiceRaw(c: Context): Int {
        val res = rawForVoice(c, voice(c))
        return if (res == 0) com.example.R.raw.adhan_egypt else res
    }

    fun isCustomVoiceId(id: String) = id.startsWith("file:")

    fun customVoice(c: Context, id: String): com.example.data.adhan.CustomAdhanVoice? =
        com.example.data.adhan.AdhanVoiceManager.loadCustomVoices(c).firstOrNull { it.id == id }

    fun voiceTitle(c: Context, id: String): String =
        voices.firstOrNull { it.first == id }?.second
            ?: customVoice(c, id)?.title
            ?: voices.first().second

    fun voiceChannel(c: Context): String = voiceChannelForId(c, voice(c))

    fun voiceChannelForId(c: Context, v: String): String {
        return when {
            isCustomVoiceId(v) -> AdhanNotificationScheduler.CHANNEL_ADHAN_CUSTOM
            v == "custom" && !hasBuiltInCustom(c) -> AdhanNotificationScheduler.CHANNEL_ADHAN
            v == "egypt" -> AdhanNotificationScheduler.CHANNEL_ADHAN
            else -> "adhan_${v}_v2"
        }
    }

    // ---- مؤذن مختلف لكل صلاة ----
    // الافتراضي: نفس المؤذن للصلوات الخمس (زي ما كان). لما الخيار يتفعّل،
    // كل صلاة تقدر يكون لها مؤذن لوحدها، واللي مش متحدد لها مؤذن تاخد المؤذن الأساسي.
    // اختيار طوبار الأساسي من نسخة قديمة يفضل للفجر فقط لحد تغيير المؤذن الأساسي.
    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun perPrayerVoiceEnabled(c: Context): Boolean = prefs(c).getBoolean("adhan_per_prayer", false)
    fun setPerPrayerVoiceEnabled(c: Context, on: Boolean) =
        prefs(c).edit().putBoolean("adhan_per_prayer", on).apply()

    fun prayerVoiceId(c: Context, idx: Int): String? =
        prefs(c).getString("adhan_voice_p$idx", null)?.takeIf { it.isNotBlank() }

    fun setPrayerVoice(c: Context, idx: Int, id: String) {
        if (idx in 0..4 && canUseForPrayer(id, idx)) {
            prefs(c).edit().putString("adhan_voice_p$idx", id).apply()
        }
    }

    fun clearPrayerVoice(c: Context, idx: Int) =
        prefs(c).edit().remove("adhan_voice_p$idx").apply()

    /** المؤذن الفعلي للصلاة: مؤذن الصلاة لو متحدد، وإلا المؤذن الأساسي. */
    fun voiceFor(c: Context, idx: Int = -1): String {
        if (idx in 0..4 && perPrayerVoiceEnabled(c)) {
            val id = prayerVoiceId(c, idx)
            if (id != null && canUseForPrayer(id, idx)) {
                // لو الصوت المحفوظ اتشال (أذان مخصص اتمسح) نرجع للأساسي بدل ما يبقى صامت
                val stillThere = when {
                    isCustomVoiceId(id) -> customVoice(c, id) != null
                    id == "custom" -> hasBuiltInCustom(c)
                    else -> true
                }
                if (stillThere) return id
            }
        }
        // Keep the old global choice for Fajr only. Other prayers get the regular default.
        if (usesLegacyFajrDefault(c) && idx == FAJR_INDEX) return FAJR_ONLY_VOICE
        return voice(c)
    }

    fun usesLegacyFajrDefault(c: Context) = savedVoice(c) == FAJR_ONLY_VOICE

    fun rawForVoiceFor(c: Context, idx: Int): Int = rawForVoice(c, voiceFor(c, idx))
    fun voiceChannelFor(c: Context, idx: Int): String = voiceChannelForId(c, voiceFor(c, idx))
    fun voiceTitleFor(c: Context, idx: Int): String = voiceTitle(c, voiceFor(c, idx))

    /** مستوى صوت الأذان/الإقامة (0..1). الافتراضي أعلى صوت. */
    fun adhanVolume(c: Context): Float = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getFloat("adhan_volume", 1f).coerceIn(0f, 1f)

    fun setAdhanVolume(c: Context, v: Float) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putFloat("adhan_volume", v.coerceIn(0f, 1f)).apply()
    }

    /**
     * تشغيل الأذان على قناة المنبه (STREAM_ALARM) بدلاً من الوسائط،
     * حتى يُسمع بوضوح عند قفل الشاشة أو كتم صوت الوسائط.
     */
    fun useAlarmStream(c: Context): Boolean =
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("adhan_use_alarm_stream", true)

    fun setUseAlarmStream(c: Context, enabled: Boolean) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("adhan_use_alarm_stream", enabled).apply()
    }

    fun isFullScreenAdhanEnabled(c: Context) =
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("fullscreen_adhan", true)
    fun setFullScreenAdhanEnabled(c: Context, enabled: Boolean) =
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("fullscreen_adhan", enabled).apply()

    /** تنبيه "الصلاة بعد قليل" قبل الأذان بـ 10 دقائق، لكل صلاة على حدة */
    const val PRE_MINUTES = 10
    val PRE_CHOICES = listOf(5, 10, 15, 20, 30, 45, 60)
    fun preMinutes(c: Context, index: Int): Int =
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("pre_minutes_$index", PRE_MINUTES)
    fun setPreMinutes(c: Context, index: Int, v: Int) =
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("pre_minutes_$index", v).apply()
    fun preVoiceEnabled(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("pre_voice", true)
    fun setPreVoiceEnabled(c: Context, on: Boolean) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("pre_voice", on).apply()
    fun prePrayerEnabled(c: Context, index: Int) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("pre_prayer_$index", true)
    fun setPrePrayerEnabled(c: Context, index: Int, enabled: Boolean) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("pre_prayer_$index", enabled).apply()

    /** الإقامة بعد الأذان بعدد دقائق يختاره المستخدم (الافتراضي 5)، لكل صلاة على حدة */
    val IQAMA_DELAYS = listOf(5, 10, 15, 20, 25)
    fun iqamaEnabled(c: Context, index: Int) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("iqama_$index", true)
    fun setIqamaEnabled(c: Context, index: Int, enabled: Boolean) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("iqama_$index", enabled).apply()
    fun iqamaDelay(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("iqama_delay", 5)
    fun setIqamaDelay(c: Context, v: Int) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("iqama_delay", v).apply()

    /** صوت إقامة اختاره المستخدم من جهاز ه (مسار الملف داخل مساحة التطبيق)، أو null للتسجيل المدمج */
    fun iqamaCustomPath(c: Context): String? = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("iqama_custom_path", null)

    fun setIqamaCustomPath(c: Context, path: String?) {
        val e = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        if (path == null) e.remove("iqama_custom_path") else e.putString("iqama_custom_path", path)
        e.apply()
    }

    private const val KEY_AZKAR = "azkar_reminders_enabled"

    fun isAzkarRemindersEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_AZKAR, true)

    fun setAzkarRemindersEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_AZKAR, enabled).apply()
    }
}
