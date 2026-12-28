package com.example.data.ruqyah

import android.content.Context
import com.example.data.quran.QuranSurahTextProvider

data class RuqyahVersePart(
    val id: String,
    val title: String,
    val category: String,
    val surahNumber: Int,
    val fromAyah: Int,
    val toAyah: Int,
    val recommendedRepeat: Int,
    val note: String
)

data class RuqyahDua(
    val id: String,
    val title: String,
    val category: String,
    val text: String,
    val repeatCount: Int,
    val source: String,
    val grade: String
)

data class RuqyahAudioTrack(
    val id: String,
    val reciter: String,
    val title: String,
    val url: String,
    val sourceNote: String
)

data class RuqyahGuideline(
    val id: String,
    val title: String,
    val body: String
)

object RuqyahData {

    /**
     * أجزاء الرقية الشرعية من القرآن الكريم:
     * تُحمّل النصوص كاملة بالتشكيل العثماني من قاعدة المصحف المدمجة دون إنترنت (QuranSurahTextProvider).
     */
    val verseParts: List<RuqyahVersePart> = listOf(
        RuqyahVersePart("fatiha", "سورة الفاتحة", "آيات أساسية", 1, 1, 7, 7, "تُسمّى الشافية، وقرأها الصحابة في الرقية فأقرّهم النبي ﷺ (صحيح البخاري)."),
        RuqyahVersePart("kursi", "آية الكرسي", "آيات الحفظ والتحصين", 2, 255, 255, 3, "أعظم آية في كتاب الله، وحرز من الشيطان حتى الصباح أو المساء (صحيح البخاري)."),
        RuqyahVersePart("baqarah_end", "خواتيم سورة البقرة", "آيات الحفظ والتحصين", 2, 285, 286, 1, "من قرأ الآيتين في ليلة كفتاه (متفق عليه)."),
        RuqyahVersePart("isra_82", "آية الشفاء والرحمة", "آيات الشفاء والسكينة", 17, 82, 82, 3, "تذكير بأن القرآن شفاءٌ ورحمةٌ للمؤمنين."),
        RuqyahVersePart("fussilat_44", "القرآن هدى وشفاء", "آيات الشفاء والسكينة", 41, 44, 44, 1, "الاستشفاء بكلام الله تعالى مع حسن اليقين والتوكل."),
        RuqyahVersePart("muminun_115", "أواخر سورة المؤمنون", "آيات الطمأنينة", 23, 115, 118, 1, "تُقرأ بتدبّر ويقين في قدرة الله ورحمته."),
        RuqyahVersePart("araf_117", "من سورة الأعراف (إبطال الباطل)", "آيات دفع الأذى", 7, 117, 122, 1, "من الآيات الجامعة التي يستشهد بها في الرقية الشرعية."),
        RuqyahVersePart("yunus_81", "من سورة يونس", "آيات دفع الأذى", 10, 81, 82, 1, "بيان أن الحق يثبت بكلمات الله سبحانه."),
        RuqyahVersePart("taha_69", "من سورة طه", "آيات دفع الأذى", 20, 69, 69, 1, "تذكير بعظمة الله وبطلان كيد المعتدين."),
        RuqyahVersePart("ikhlas", "سورة الإخلاص", "المعوذات", 112, 1, 4, 3, "تعدل ثلث القرآن، وتُقرأ مع المعوذتين ثلاث مرات (سنن أبي داود)."),
        RuqyahVersePart("falaq", "سورة الفلق", "المعوذات", 113, 1, 5, 3, "استعاذة بالله من شر ما خلق ومن شر النفاثات والحاسد (صحيح مسلم)."),
        RuqyahVersePart("nas", "سورة الناس", "المعوذات", 114, 1, 6, 3, "استعاذة بالله من شر الوسواس الخناس (صحيح مسلم).")
    )

    /** تحميل نص الآيات بالتشكيل الكامل من المصحف المحلي. */
    fun loadVerseText(part: RuqyahVersePart): String {
        val ayahs = QuranSurahTextProvider.getAyahsForSurah(part.surahNumber)
        if (ayahs.isEmpty()) return ""
        return ayahs
            .filter { it.numberInSurah in part.fromAyah..part.toAyah }
            .joinToString(" ") { "${it.text} ﴿${it.numberInSurah}﴾" }
    }

    /** أدعية الرقية النبوية الصحيحة موثّقة بمصدرها ودرجتها. */
    val propheticDuas: List<RuqyahDua> = listOf(
        RuqyahDua(
            id = "dua_shafee",
            title = "دعاء الشفاء الجامع",
            category = "أدعية الشفاء",
            text = "اللَّهُمَّ رَبَّ النَّاسِ أَذْهِبِ الْبَاسَ، اشْفِهِ وَأَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ، شِفَاءً لَا يُغَادِرُ سَقَمًا.",
            repeatCount = 3,
            source = "صحيح البخاري (5675) وصحيح مسلم (2191)",
            grade = "متفق عليه — صحيح"
        ),
        RuqyahDua(
            id = "dua_jibril",
            title = "رقية جبريل عليه السلام للنبي ﷺ",
            category = "رقية نبوية",
            text = "بِاسْمِ اللَّهِ أَرْقِيكَ، مِنْ كُلِّ شَيْءٍ يُؤْذِيكَ، مِنْ شَرِّ كُلِّ نَفْسٍ أَوْ عَيْنِ حَاسِدٍ، اللَّهُ يَشْفِيكَ، بِاسْمِ اللَّهِ أَرْقِيكَ.",
            repeatCount = 3,
            source = "صحيح مسلم (2186)",
            grade = "صحيح"
        ),
        RuqyahDua(
            id = "dua_pain",
            title = "عند وضع اليد على موضع الألم",
            category = "أدعية الشفاء",
            text = "بِسْمِ اللَّهِ (ثلاثًا). أَعُوذُ بِاللَّهِ وَقُدْرَتِهِ مِنْ شَرِّ مَا أَجِدُ وَأُحَاذِرُ (سبع مرات).",
            repeatCount = 7,
            source = "صحيح مسلم (2202)",
            grade = "صحيح"
        ),
        RuqyahDua(
            id = "dua_kalimat",
            title = "الاستعاذة بكلمات الله التامات",
            category = "التحصين",
            text = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّةِ مِنْ كُلِّ شَيْطَانٍ وَهَامَّةٍ، وَمِنْ كُلِّ عَيْنٍ لَامَّةٍ.",
            repeatCount = 3,
            source = "صحيح البخاري (3371)",
            grade = "صحيح"
        ),
        RuqyahDua(
            id = "dua_arsh",
            title = "دعاء عيادة المريض",
            category = "أدعية الشفاء",
            text = "أَسْأَلُ اللَّهَ الْعَظِيمَ رَبَّ الْعَرْشِ الْعَظِيمِ أَنْ يَشْفِيَكَ.",
            repeatCount = 7,
            source = "سنن أبي داود (3106) والترمذي (2083)",
            grade = "صحيح"
        ),
        RuqyahDua(
            id = "dua_makhloq",
            title = "التحصين من كل شر",
            category = "التحصين",
            text = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.",
            repeatCount = 3,
            source = "صحيح مسلم (2708)",
            grade = "صحيح"
        ),
        RuqyahDua(
            id = "dua_la_yadhurr",
            title = "بسم الله الذي لا يضر مع اسمه شيء",
            category = "التحصين",
            text = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
            repeatCount = 3,
            source = "سنن أبي داود (5088) والترمذي (3388)",
            grade = "حسن صحيح"
        ),
        RuqyahDua(
            id = "dua_afiyah",
            title = "سؤال العافية والستر",
            category = "التحصين",
            text = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي دِينِي وَدُنْيَايَ وَأَهْلِي وَمَالِي.",
            repeatCount = 1,
            source = "سنن أبي داود (5074)",
            grade = "صحيح"
        )
    )

    /** تسجيلات صوتية موثقة للرقية الشرعية من أرشيف الإنترنت (archive.org/details/al-ruqyah). */
    val audioTracks: List<RuqyahAudioTrack> = listOf(
        RuqyahAudioTrack(
            id = "ruqyah_muaiqly",
            reciter = "الشيخ ماهر المعيقلي",
            title = "الرقية الشرعية الكاملة",
            url = "https://archive.org/download/al-ruqyah/Al%20Ruqyah%20Al%20Shariah%20Full%20By%20Sheikh%20Maher%20Al%20Muaiqly.mp3",
            sourceNote = "أرشيف الإنترنت (archive.org/details/al-ruqyah)"
        ),
        RuqyahAudioTrack(
            id = "ruqyah_afasy",
            reciter = "الشيخ مشاري راشد العفاسي",
            title = "الرقية الشرعية الكاملة",
            url = "https://archive.org/download/al-ruqyah/Al%20Ruqyah%20Al%20Shariah%20Full%20By%20Sheikh%20Mishary%20Rashid%20Al%20Fasy.mp3",
            sourceNote = "أرشيف الإنترنت (archive.org/details/al-ruqyah)"
        ),
        RuqyahAudioTrack(
            id = "ruqyah_sudais",
            reciter = "الشيخ عبد الرحمن السديس",
            title = "الرقية الشرعية الكاملة",
            url = "https://archive.org/download/al-ruqyah/Al%20Ruqyah%20Al%20Shariah%20Full%20by%20Sheikh%20Abdel%20Rahman%20Al-Sudais.mp3",
            sourceNote = "أرشيف الإنترنت (archive.org/details/al-ruqyah)"
        ),
        RuqyahAudioTrack(
            id = "ruqyah_abkar",
            reciter = "الشيخ إدريس أبكر",
            title = "الرقية الشرعية الكاملة",
            url = "https://archive.org/download/al-ruqyah/Al%20Ruqyah%20Al%20Shariah%20Full%20by%20Sheikh%20Idrees%20Abkar.mp3",
            sourceNote = "أرشيف الإنترنت (archive.org/details/al-ruqyah)"
        ),
        RuqyahAudioTrack(
            id = "ruqyah_ghamdi",
            reciter = "الشيخ سعد الغامدي",
            title = "الرقية الشرعية الكاملة",
            url = "https://archive.org/download/al-ruqyah/Al%20Ruqyah%20Al%20Shariah%20Full%20By%20Sheikh%20Saad%20Al%20Ghamdi.mp3",
            sourceNote = "أرشيف الإنترنت (archive.org/details/al-ruqyah)"
        ),
        RuqyahAudioTrack(
            id = "ruqyah_shuraim",
            reciter = "الشيخ سعود الشريم",
            title = "الرقية الشرعية الكاملة",
            url = "https://archive.org/download/al-ruqyah/Al%20Ruqyah%20Al%20Shariah%20Full%20By%20Sheikh%20Saood%20As%20Shuraim.mp3",
            sourceNote = "أرشيف الإنترنت (archive.org/details/al-ruqyah)"
        )
    )

    val guidelines: List<RuqyahGuideline> = listOf(
        RuqyahGuideline(
            id = "g1",
            title = "ما هي الرقية الشرعية الصحيحة؟",
            body = "الرقية عبادة ودعاء وتوسّل إلى الله بكلامه العزيز وبأسمائه وصفاته وبالأدعية النبوية الصحيحة الثابتة في السنة، مع صدق اللجوء إلى الله وحده."
        ),
        RuqyahGuideline(
            id = "g2",
            title = "شروط قبول الرقية شرعًا",
            body = "١) أن تكون بكلام الله تعالى أو بأسمائه وصفاته أو بالأدعية النبوية المأثورة.\n٢) أن تكون باللسان العربي أو بما يُفهم معناه.\n٣) أن يُعتقد أنها لا تؤثر بذاتها، بل بإذن الله وقدرته وحده."
        ),
        RuqyahGuideline(
            id = "g3",
            title = "الرقية لا تُغني عن العلاج الطبي",
            body = "التداوي واستشارة الأطباء المختصين من الأخذ بالأسباب المشروعة التي أمر بها النبي ﷺ بقوله: «تداووا عباد الله». والرقية الشرعية دعاء واستشفاء روحي يُجمع بينها وبين العلاج الطبي الموثوق ولا تُعد بديلًا عنه."
        ),
        RuqyahGuideline(
            id = "g4",
            title = "ما يجب الحذر منه والابتعاد عنه",
            body = "تُحرّم شرعًا التمائم والطلاسم والحروف المقطعة غير المفهومة والاستعانة بالكهان أو المشعوذين أو ادّعاء علم الغيب. احرص دائمًا على الرقية النقية الموافقة للكتاب والسنة."
        ),
        RuqyahGuideline(
            id = "g5",
            title = "الأفضل أن يرقي المسلم نفسه",
            body = "يستحب للمسلم أن يقرأ الرقية على نفسه وأهله بيقين وخشوع، ويداوم على أذكار الصباح والمساء والنوم والصلاة على وقتها."
        )
    )
}

/** حفظ المفضلة وآخر موضع قراءة وعدد التكرار لقسم الرقية الشرعية. */
object RuqyahPrefs {
    private const val PREFS = "tarteeli_ruqyah_prefs"
    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favorites(c: Context): Set<String> =
        p(c).getStringSet("favs", emptySet())?.toSet() ?: emptySet()

    fun toggleFavorite(c: Context, id: String): Set<String> {
        val cur = favorites(c).toMutableSet()
        if (!cur.add(id)) cur.remove(id)
        p(c).edit().putStringSet("favs", cur).apply()
        return cur
    }

    fun lastReadId(c: Context): String? = p(c).getString("last_id", null)
    fun lastReadTitle(c: Context): String? = p(c).getString("last_title", null)

    fun saveLastRead(c: Context, id: String, title: String) {
        p(c).edit().putString("last_id", id).putString("last_title", title).apply()
    }

    fun repeatTarget(c: Context): Int = p(c).getInt("repeat_target", 1)
    fun saveRepeatTarget(c: Context, count: Int) {
        p(c).edit().putInt("repeat_target", count).apply()
    }
}
