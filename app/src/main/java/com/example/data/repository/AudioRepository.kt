package com.example.data.repository

import com.example.data.local.FavoriteTrackEntity
import com.example.data.local.TarteeliDao
import com.example.data.model.AudioSurahItem
import com.example.data.model.RadioStation
import com.example.data.model.Reciter
import com.example.data.quran.QuranDataProvider
import kotlinx.coroutines.flow.Flow

class AudioRepository(private val dao: TarteeliDao) {

    // Egyptian & Islamic World Reciters
    val recitersList: List<Reciter> = listOf(
        // Egyptian Masters (أعلام دولة التلاوة المصرية)
        Reciter(
            id = "islam_sobhi",
            name = "الشيخ إسلام صبحي",
            nationality = "مصر",
            riwayah = "حفص عن عاصم (مرتل)",
            isEgyptian = true,
            serverUrl = "https://cdn.mp3quran.net/audio/islam-sobhi/r1/",
            availableSurahs = (1..114).toSet() - setOf(37, 39, 40, 45, 65)
        ),
        Reciter(
            id = "shahat_anwar",
            name = "الشيخ الشحات محمد أنور",
            nationality = "مصر",
            riwayah = "حفص عن عاصم (مرتل)",
            isEgyptian = true,
            serverUrl = "https://archive.org/download/way2sona_20151219_2128/"
        ),
        Reciter(
            id = "minshawi_murattal",
            name = "الشيخ محمد صديق المنشاوي",
            nationality = "مصر",
            riwayah = "حفص عن عاصم (مرتل)",
            isEgyptian = true,
            serverUrl = "https://server10.mp3quran.net/minsh/"
        ),
        Reciter(
            id = "abdulbasit_murattal",
            name = "الشيخ عبد الباسط عبد الصمد",
            nationality = "مصر",
            riwayah = "حفص عن عاصم (مرتل)",
            isEgyptian = true,
            serverUrl = "https://server7.mp3quran.net/basit/"
        ),
        Reciter(
            id = "hussary",
            name = "الشيخ محمود خليل الحصري",
            nationality = "مصر",
            riwayah = "حفص عن عاصم (مرتل)",
            isEgyptian = true,
            serverUrl = "https://server13.mp3quran.net/husr/"
        ),
        Reciter(
            id = "mustafa_ismail",
            name = "الشيخ مصطفى إسماعيل",
            nationality = "مصر",
            riwayah = "حفص عن عاصم",
            isEgyptian = true,
            serverUrl = "https://server8.mp3quran.net/mustafa/"
        ),
        Reciter(
            id = "tablawi",
            name = "الشيخ محمد محمود الطبلاوي",
            nationality = "مصر",
            riwayah = "حفص عن عاصم",
            isEgyptian = true,
            serverUrl = "https://server12.mp3quran.net/tblawi/"
        ),
        Reciter(
            id = "rifat",
            name = "الشيخ محمد رفعت",
            nationality = "مصر",
            riwayah = "تلاوات نادرة ومجودة",
            isEgyptian = true,
            serverUrl = "https://cdn.mp3quran.net/audio/muhammad-refaat/r1/",
            availableSurahs = setOf(1,10,11,12,17,18,19,20,48,54,55,56,69,72,73,75,76,77,78,79,81,82,83,85,86,87,88,89,96,98,100)
        ),
        Reciter(
            id = "banna",
            name = "الشيخ محمود علي البنا",
            nationality = "مصر",
            riwayah = "حفص عن عاصم (مرتل)",
            isEgyptian = true,
            serverUrl = "https://server8.mp3quran.net/bna/"
        ),

        // Islamic World Masters (كبار قراء العالم الإسلامي)
        Reciter(
            id = "sudais",
            name = "الشيخ عبد الرحمن السديس",
            nationality = "المملكة العربية السعودية",
            riwayah = "حفص عن عاصم",
            isEgyptian = false,
            serverUrl = "https://server11.mp3quran.net/sds/"
        ),
        Reciter(
            id = "shuraim",
            name = "الشيخ سعود الشريم",
            nationality = "المملكة العربية السعودية",
            riwayah = "حفص عن عاصم",
            isEgyptian = false,
            serverUrl = "https://server7.mp3quran.net/shur/"
        ),
        Reciter(
            id = "muaiqly",
            name = "الشيخ ماهر المعيقلي",
            nationality = "المملكة العربية السعودية",
            riwayah = "حفص عن عاصم",
            isEgyptian = false,
            serverUrl = "https://server12.mp3quran.net/maher/"
        ),
        Reciter(
            id = "afasy",
            name = "الشيخ مشاري راشد العفاسي",
            nationality = "الكويت",
            riwayah = "حفص عن عاصم",
            isEgyptian = false,
            serverUrl = "https://server8.mp3quran.net/afs/"
        ),
        Reciter(
            id = "dosari",
            name = "الشيخ ياسر الدوسري",
            nationality = "المملكة العربية السعودية",
            riwayah = "حفص عن عاصم",
            isEgyptian = false,
            serverUrl = "https://server11.mp3quran.net/yasser/"
        ),
        Reciter(
            id = "ghamdi",
            name = "الشيخ سعد الغامدي",
            nationality = "المملكة العربية السعودية",
            riwayah = "حفص عن عاصم",
            isEgyptian = false,
            serverUrl = "https://server7.mp3quran.net/s_gmd/"
        ),
        Reciter(
            id = "ajmy",
            name = "الشيخ أحمد بن علي العجمي",
            nationality = "المملكة العربية السعودية",
            riwayah = "حفص عن عاصم",
            isEgyptian = false,
            serverUrl = "https://server10.mp3quran.net/ajm/"
        ),
        Reciter(
            id = "hudhaifi",
            name = "الشيخ علي الحذيفي",
            nationality = "المملكة العربية السعودية",
            riwayah = "حفص عن عاصم",
            isEgyptian = false,
            serverUrl = "https://server9.mp3quran.net/hthfi/"
        ),
        Reciter(
            id = "qatami",
            name = "الشيخ ناصر القطامي",
            nationality = "المملكة العربية السعودية",
            riwayah = "حفص عن عاصم",
            isEgyptian = false,
            serverUrl = "https://server6.mp3quran.net/qtm/"
        )
    )

    // Radio Stations
    val radioStations: List<RadioStation> = listOf(
        RadioStation(
            id = "cairo_quran",
            name = "إذاعة القرآن الكريم من القاهرة",
            subtitle = "بث مباشر رسمي مستمر ٢٤ ساعة",
            streamUrl = "https://stream.radiojar.com/8s5u5tpdtwzuv",
            country = "مصر"
        ),
        RadioStation(
            id = "mecca_live",
            name = "إذاعة القرآن الكريم من مكة المكرمة",
            subtitle = "تلاوات الحرم المكي الشريف",
            streamUrl = "https://stream.radiojar.com/4wqre23fytzuv",
            country = "السعودية"
        ),
        RadioStation(
            id = "recitations_cairo",
            name = "إذاعة كبار القراء المصريين",
            subtitle = "المنشاوي، عبد الباسط، الحصري، مصطفى إسماعيل",
            streamUrl = "https://qurango.net/radio/tarateel",
            country = "مصر"
        ),
        RadioStation(
            id = "tafsir_radio",
            name = "إذاعة تفسير القرآن الكريم",
            subtitle = "تفسير وبيان معاني القرآن على مدار الساعة",
            streamUrl = "https://qurango.net/radio/tafseer",
            country = "مصر"
        ),
        RadioStation(
            id = "ajmy_radio",
            name = "إذاعة الشيخ أحمد العجمي",
            subtitle = "تلاوات متتابعة بصوت الشيخ أحمد بن علي العجمي",
            streamUrl = "https://qurango.net/radio/ahmad_alajmy",
            country = "السعودية"
        ),
        RadioStation(
            id = "dosari_radio",
            name = "إذاعة الشيخ ياسر الدوسري",
            subtitle = "تلاوات متواصلة بصوت الشيخ ياسر الدوسري",
            streamUrl = "https://qurango.net/radio/yasser_aldosari",
            country = "السعودية"
        )
    )

    fun getSurahsForReciter(reciter: Reciter): List<AudioSurahItem> {
        return QuranDataProvider.surahList.filter { reciter.availableSurahs?.contains(it.number) ?: true }.map { surah ->
            val formattedNumber = String.format(java.util.Locale.ROOT, "%03d", surah.number)
            val audioUrl = "${reciter.serverUrl}$formattedNumber.mp3"
            AudioSurahItem(
                surahNumber = surah.number,
                surahName = surah.name,
                reciterName = reciter.name,
                audioUrl = audioUrl,
                durationText = "${surah.versesCount} آية"
            )
        }
    }

    val favoriteTracks: Flow<List<FavoriteTrackEntity>> = dao.getFavoriteTracks()

    suspend fun toggleFavorite(reciterId: String, reciterName: String, surahNumber: Int, surahName: String, audioUrl: String) {
        val isFav = dao.isTrackFavorite(reciterId, surahNumber)
        if (isFav) {
            dao.removeFavoriteTrack(reciterId, surahNumber)
        } else {
            dao.insertFavoriteTrack(
                FavoriteTrackEntity(
                    reciterId = reciterId,
                    reciterName = reciterName,
                    surahNumber = surahNumber,
                    surahName = surahName,
                    audioUrl = audioUrl
                )
            )
        }
    }
}
