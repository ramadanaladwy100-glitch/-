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

    // تسجيلات أذان من أرشيف الإنترنت (archive.org)، مجموعة مرخّصة CC BY-NC-ND 4.0
    // https://archive.org/details/Mp3CollectionAdzan
    private const val BASE = "https://archive.org/download/Mp3CollectionAdzan"

    // الأذان المصري
    val egyptianAdhan: List<AdhanItem> = listOf(
        AdhanItem(
            id = "eg_classic",
            title = "الأذان المصري",
            muezzin = "على الطريقة المصرية",
            place = "مصر",
            audioUrl = "$BASE/Adzan%20%28Egypt%29.mp3",
            isEgyptian = true
        ),
        AdhanItem(
            id = "eg_2",
            title = "الأذان المصري - تسجيل آخر",
            muezzin = "على الطريقة المصرية",
            place = "مصر",
            audioUrl = "$BASE/adzan-mesir2.mp3",
            isEgyptian = true
        ),
        AdhanItem(
            id = "eg_fajr",
            title = "أذان الفجر المصري",
            muezzin = "على الطريقة المصرية (بالترتيل)",
            place = "مصر",
            audioUrl = "$BASE/adzan_subuh-mesir.mp3",
            isEgyptian = true
        ),
        AdhanItem(
            id = "eg_3",
            title = "أذان من مصر",
            muezzin = "تسجيل من مصر",
            place = "مصر",
            audioUrl = "$BASE/athan_egypt.mp3",
            isEgyptian = true
        )
    )

    // أذان من أنحاء العالم الإسلامي (مجموعات archive.org موثّقة ومفتوحة)
    private const val BASE_NOTIF = "https://archive.org/download/adhan.notifications"

    val worldAdhan: List<AdhanItem> = listOf(
        AdhanItem(
            id = "makkah",
            title = "أذان الحرم المكي",
            muezzin = "من مكة المكرمة",
            place = "مكة المكرمة",
            audioUrl = "$BASE/Adzan%20%28%20Makkah%20%29.mp3"
        ),
        AdhanItem(
            id = "madinah",
            title = "أذان الحرم النبوي",
            muezzin = "من المدينة المنورة",
            place = "المدينة المنورة",
            audioUrl = "$BASE/Adzan%20%28%20Madina%20%29.mp3"
        ),
        AdhanItem(
            id = "aqsa",
            title = "أذان المسجد الأقصى",
            muezzin = "من القدس",
            place = "فلسطين",
            audioUrl = "$BASE/Adzan%20%28%20Alaqsa%20%29.mp3"
        ),
        AdhanItem(
            id = "afasy",
            title = "الأذان — مشاري العفاسي",
            muezzin = "الشيخ مشاري بن راشد العفاسي",
            place = "الكويت",
            audioUrl = "$BASE/A%20Very%20Beautiful%20Adzan%20by%20Mishary%20Al%20Afasy.mp3"
        ),
        AdhanItem(
            id = "afasy_fajr",
            title = "أذان الفجر — مشاري العفاسي",
            muezzin = "الشيخ مشاري بن راشد العفاسي",
            place = "الكويت",
            audioUrl = "$BASE_NOTIF/Mishary_Rashid_al_Afasy_Fajr_Adhan.mp3"
        ),
        AdhanItem(
            id = "afasy_fajr_dua",
            title = "أذان الفجر مع الدعاء — العفاسي",
            muezzin = "الشيخ مشاري بن راشد العفاسي",
            place = "الكويت",
            audioUrl = "$BASE_NOTIF/Mishary_Rashid_al_Afasy_Fajr_Adhan_with_Dua.mp3"
        ),
        AdhanItem(
            id = "qatami",
            title = "الأذان — ناصر القطامي",
            muezzin = "الشيخ ناصر القطامي",
            place = "السعودية",
            audioUrl = "$BASE_NOTIF/Nasser_al_Qatami_Adhan.mp3"
        ),
        AdhanItem(
            id = "qatami_dua",
            title = "الأذان مع الدعاء — ناصر القطامي",
            muezzin = "الشيخ ناصر القطامي",
            place = "السعودية",
            audioUrl = "$BASE_NOTIF/Nasser_al_Qatami_Adhan_with_Dua.mp3"
        )
    )
}
