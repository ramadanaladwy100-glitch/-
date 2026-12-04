package com.example.data.library

data class LibraryBook(
    val id: String,
    val title: String,
    val author: String,
    val description: String,
    val pdfUrl: String,
    val sourceUrl: String,
    val license: String,
    val sizeMb: Int?
)

object BookLibrary {

    val BOOKS: List<LibraryBook> = listOf(
        LibraryBook(
            id = "hayat_muhammad",
            title = "حياة محمد",
            author = "محمد حسين هيكل",
            description = "سيرة النبي ﷺ عرضًا أدبيًّا موثّقًا من المصادر الأولى.",
            pdfUrl = "https://downloads.hindawi.org/books/20604026.pdf",
            sourceUrl = "https://www.hindawi.org/books/20604026/",
            license = "صادرة ومتاحة مجانًا من مؤسسة هنداوي بشكل قانوني؛ نص الكتاب في نطاق الملكية العامة.",
            sizeMb = null
        ),
        LibraryBook(
            id = "abqariyat_muhammad",
            title = "عبقرية محمد",
            author = "عباس محمود العقاد",
            description = "قراءة في شخصية النبي ﷺ وعبقريته في الدعوة والقيادة.",
            pdfUrl = "https://downloads.hindawi.org/books/15814636.pdf",
            sourceUrl = "https://www.hindawi.org/books/15814636/",
            license = "صادرة ومتاحة مجانًا من مؤسسة هنداوي بشكل قانوني؛ نص الكتاب في نطاق الملكية العامة.",
            sizeMb = null
        ),
        LibraryBook(
            id = "ala_hamish_alsira",
            title = "على هامش السيرة",
            author = "طه حسين",
            description = "قراءة أدبية في السيرة النبوية، في مجلدات.",
            pdfUrl = "https://downloads.hindawi.org/books/37420520.pdf",
            sourceUrl = "https://www.hindawi.org/books/37420520/",
            license = "متاحة مجانًا بموجب اتفاق قانوني بين مؤسسة هنداوي وأسرة الدكتور طه حسين.",
            sizeMb = null
        ),
        LibraryBook(
            id = "fajr_alislam",
            title = "فجر الإسلام",
            author = "أحمد أمين",
            description = "حياة العقل العربي في صدر الإسلام: الفقه والحديث والفرق.",
            pdfUrl = "https://downloads.hindawi.org/books/92024806.pdf",
            sourceUrl = "https://www.hindawi.org/books/92024806/",
            license = "صادرة ومتاحة مجانًا من مؤسسة هنداوي بشكل قانوني؛ نص الكتاب في نطاق الملكية العامة.",
            sizeMb = null
        ),
        LibraryBook(
            id = "sirat_ibn_hisham",
            title = "سيرة ابن هشام (المجلد الأول)",
            author = "عبد الملك بن هشام",
            description = "أشهر كتب السيرة النبوية، منقولًا عن ابن إسحاق.",
            pdfUrl = "https://upload.wikimedia.org/wikisource/ar/0/0d/%D8%B3%D9%8A%D8%B1%D8%A9_%D8%A7%D8%A8%D9%86_%D9%87%D8%B4%D8%A7%D9%85_1.pdf",
            sourceUrl = "https://ar.wikisource.org/wiki/%D9%85%D9%84%D9%81:%D8%B3%D9%8A%D8%B1%D8%A9_%D8%A7%D8%A8%D9%86_%D9%87%D8%B4%D8%A7%D9%85_1.pdf",
            license = "الملكية العامة في كل العالم؛ المؤلف مات منذ أكثر من مئة سنة (ويكي مصدر).",
            sizeMb = 7
        ),
        LibraryBook(
            id = "sahih_bukhari",
            title = "صحيح البخاري",
            author = "محمد بن إسماعيل البخاري",
            description = "أصح كتب الحديث بعد كتاب الله.",
            pdfUrl = "https://upload.wikimedia.org/wikisource/ar/c/c0/%D8%B5%D8%AD%D9%8A%D8%AD_%D8%A7%D9%84%D8%A8%D8%AE%D8%A7%D8%B1%D9%8A.pdf",
            sourceUrl = "https://ar.wikisource.org/wiki/%D9%85%D9%84%D9%81:%D8%B5%D8%AD%D9%8A%D8%AD_%D8%A7%D9%84%D8%A8%D8%AE%D8%A7%D8%B1%D9%8A.pdf",
            license = "الملكية العامة؛ انتهت مدة حفظ الحقوق (ويكي مصدر).",
            sizeMb = 52
        ),
        LibraryBook(
            id = "sahih_muslim",
            title = "صحيح مسلم",
            author = "مسلم بن الحجاج",
            description = "ثاني الصحيحين، بترتيب مسلم وشروطه.",
            pdfUrl = "https://upload.wikimedia.org/wikisource/ar/d/da/%D8%B5%D8%AD%D9%8A%D8%AD_%D9%85%D8%B3%D9%84%D9%85.pdf",
            sourceUrl = "https://ar.wikisource.org/wiki/%D9%85%D9%84%D9%81:%D8%B5%D8%AD%D9%8A%D8%AD_%D9%85%D8%B3%D9%84%D9%85.pdf",
            license = "الملكية العامة؛ انتهت مدة حفظ الحقوق (ويكي مصدر).",
            sizeMb = 44
        ),
        LibraryBook(
            id = "riyad_alsalihin",
            title = "رياض الصالحين",
            author = "يحيى بن شرف النووي",
            description = "أبواب في الأخلاق والآداب والعبادات، أحاديث مختارة.",
            pdfUrl = "https://upload.wikimedia.org/wikisource/ar/0/06/%D8%B1%D9%8A%D8%A7%D8%B6_%D8%A7%D9%84%D8%B5%D8%A7%D9%84%D8%AD%D9%8A%D9%86.pdf",
            sourceUrl = "https://ar.wikisource.org/wiki/%D9%85%D9%84%D9%81:%D8%B1%D9%8A%D8%A7%D8%B6_%D8%A7%D9%84%D8%B5%D8%A7%D9%84%D8%AD%D9%8A%D9%86.pdf",
            license = "الملكية العامة؛ انتهت مدة حفظ الحقوق (ويكي مصدر).",
            sizeMb = 10
        ),
        LibraryBook(
            id = "arbaeen_nawawiya",
            title = "الأربعون النووية وشرحها",
            author = "يحيى بن شرف النووي",
            description = "اثنان وأربعون حديثًا تجمع أصول الدين، مع الشرح.",
            pdfUrl = "https://upload.wikimedia.org/wikisource/ar/7/71/%D8%A7%D9%84%D8%A3%D8%B1%D8%A8%D8%B9%D9%88%D9%86_%D8%A7%D9%84%D9%86%D9%88%D9%88%D9%8A%D8%A9_%D9%88%D8%B4%D8%B1%D8%AD%D9%87%D8%A7.pdf",
            sourceUrl = "https://ar.wikisource.org/wiki/%D9%85%D9%84%D9%81:%D8%A7%D9%84%D8%A3%D8%B1%D8%A8%D8%B9%D9%88%D9%86_%D8%A7%D9%84%D9%86%D9%88%D9%88%D9%8A%D8%A9_%D9%88%D8%B4%D8%B1%D8%AD%D9%87%D8%A7.pdf",
            license = "الملكية العامة؛ انتهت مدة حفظ الحقوق (ويكي مصدر).",
            sizeMb = 2
        )
    )

    fun fileFor(dir: java.io.File, book: LibraryBook): java.io.File = java.io.File(dir, book.id + ".pdf")
}
