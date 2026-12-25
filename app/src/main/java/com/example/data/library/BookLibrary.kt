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
        )
    )

    fun fileFor(dir: java.io.File, book: LibraryBook): java.io.File = java.io.File(dir, book.id + ".pdf")
}
