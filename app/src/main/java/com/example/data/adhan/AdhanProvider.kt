package com.example.data.adhan

data class AdhanItem(
    val id: String,
    val title: String,
    val muezzin: String,
    val place: String,
    val audioUrl: String,
    val isEgyptian: Boolean = false
)

object AdhanProvider {

    // تسجيلات الأذان من موقع إسلام ويب (islamweb.net) التابع لوزارة الأوقاف والشؤون الإسلامية بقطر
    private const val BASE = "https://quran-fjamfcbbeybteyat.z01.azurefd.net/Audio3/Adan"

    // الأذان المصري
    val egyptianAdhan: List<AdhanItem> = listOf(
        AdhanItem(
            id = "eg_refaat",
            title = "أذان القاهرة (التسجيل التاريخي الشهير)",
            muezzin = "الشيخ محمد رفعت",
            place = "مصر",
            audioUrl = "$BASE/1027.mp3",
            isEgyptian = true
        ),
        AdhanItem(
            id = "eg_kabara_rast",
            title = "أذان على مقام رست - سنة 1957",
            muezzin = "الشيخ محمد صلاح الدين كبارة",
            place = "مصر",
            audioUrl = "$BASE/320766.mp3",
            isEgyptian = true
        )
    )

    // أذان من أنحاء العالم الإسلامي
    val worldAdhan: List<AdhanItem> = listOf(
        AdhanItem(
            id = "makkah_mulla",
            title = "أذان الحرم المكي",
            muezzin = "الشيخ علي بن أحمد ملا",
            place = "مكة المكرمة",
            audioUrl = "$BASE/1010.mp3"
        ),
        AdhanItem(
            id = "hijazi_kabara",
            title = "الأذان الحجازي",
            muezzin = "الشيخ محمد صلاح الدين كبارة",
            place = "الحجاز",
            audioUrl = "$BASE/320767.mp3"
        ),
        AdhanItem(
            id = "palestine",
            title = "أذان من فلسطين",
            muezzin = "الشيخ صهيب هاني خطبا",
            place = "فلسطين",
            audioUrl = "$BASE/163562.mp3"
        ),
        AdhanItem(
            id = "afasy",
            title = "الأذان",
            muezzin = "الشيخ مشاري بن راشد العفاسي",
            place = "الكويت",
            audioUrl = "$BASE/168408.mp3"
        )
    )
}
