package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.islamiclib.IslamicLibrary
import com.example.data.islamiclib.IslamicReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * المكتبة الإسلامية: المانيفست، والنصوص، والأغلفة، والبحث.
 * القاعدة: مفيش كتاب «متاح» من غير نص فعلي، ومفيش كتاب من غير غلاف.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = AlarmTestApp::class)
class IslamicLibraryTest {

    private val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val books = IslamicLibrary.load(ctx)

    @Test
    fun manifest_lists_every_book() {
        assertEquals("عدد الكتب", 15, books.size)
        assertTrue("لازم ١٥ كتاب مسجلين", books.map { it.slug }.toSet().size == 15)
        val raheeq = books.first { it.slug == "raheeq" }
        assertTrue("الرحيق المختوم لازم يبقى «غير متاح»", !raheeq.available)
        assertTrue("الرحيق المختوم مالوش ملف", raheeq.kind == "unavailable")
    }

    @Test
    fun every_available_book_has_a_real_text() {
        for (b in books.filter { it.available && it.bundled }) {
            val pages = IslamicReader.pages(ctx, b)
            assertTrue("«${b.name}» طلعت صفحاته فاضية", pages.isNotEmpty())
            val chars = pages.sumOf { it.body.length }
            assertTrue("«${b.name}» نصه قصير أوي ($chars حرف)", chars > 500)
        }
    }

    @Test
    fun hadith_books_are_paged_from_the_bundled_json() {
        for (slug in listOf("bukhari", "muslim")) {
            val b = books.first { it.slug == slug }
            val pages = IslamicReader.pages(ctx, b)
            assertTrue("«${b.name}» صفحاته قليلة: ${pages.size}", pages.size > 200)
            assertTrue("أول صفحة فاضية", pages.first().body.length > 50)
        }
    }

    @Test
    fun every_book_has_a_cover() {
        assertTrue("فيه كتاب من غير غلاف", IslamicLibrary.coversComplete(books))
        for (b in books) {
            assertNotNull(b.slug, IslamicLibrary.coverOf(b.slug))
            assertTrue("غلاف «${b.name}» مش موجود", IslamicLibrary.coverOf(b.slug) != 0)
        }
    }

    @Test
    fun download_books_point_to_the_public_repo() {
        val big = books.filter { it.needsDownload }
        assertTrue("لازم يكون فيه كتب بتنزل", big.isNotEmpty())
        for (b in big) assertTrue("«${b.name}» مش محدد كنزيل", b.kind == "download")
    }

    @Test
    fun search_finds_a_known_word() {
        val nawawi = books.first { it.slug == "nawawi40" }
        val pages = IslamicReader.pages(ctx, nawawi)
        val hits = IslamicReader.search(pages, "النيات")
        assertTrue("بحث «النيات» مالقاش حاجة في الأربعين", hits.isNotEmpty())
    }

    @Test
    fun wrapped_lines_are_joined_into_one_paragraph() {
        val pages = IslamicReader.paginate("أ ب\nج د\n\nه و\n")
        assertTrue(pages.isNotEmpty())
        assertTrue("الأسطر المقطوعة ما اتلزقتش", pages.first().body.contains("أ ب ج د"))
    }

    @Test
    fun every_book_carries_its_source_and_license() {
        for (b in books) {
            assertTrue("«${b.name}» من غير مصدر", b.source.isNotBlank())
            if (b.available) assertTrue("«${b.name}» من غير أساس ترخيص", b.license.isNotBlank())
        }
    }

    @Test
    fun hadith_books_use_the_new_reader_with_numbers_and_search() {
        val bukhari = books.first { it.slug == "bukhari" }
        val pages = IslamicReader.pages(ctx, bukhari)
        // ترقيم الأحاديث ظاهر في النص
        assertTrue("أرقام الأحاديث مش ظاهرة", pages.first().body.contains("•"))
        // البحث جوه الكتاب شغال على النص مش على PDF
        val hits = IslamicReader.search(pages, "الوحي")
        assertTrue("البحث في البخاري مالقاش «الوحي»", hits.isNotEmpty())
        // ومسلم كمان
        val muslim = books.first { it.slug == "muslim" }
        assertTrue("مسلم مفيهوش صفحات", IslamicReader.pages(ctx, muslim).size > 200)
    }

    @Test
    fun the_old_pdf_list_does_not_duplicate_library_books() {
        val ids = com.example.data.library.BookLibrary.BOOKS.map { it.id }
        for (dup in listOf("sahih_bukhari", "sahih_muslim", "riyad_alsalihin", "arbaeen_nawawiya", "sirat_ibn_hisham")) {
            assertTrue("«$dup» لسه مكرر في قسم الكتب القديم", !ids.contains(dup))
        }
    }

    @Test
    fun search_ignores_diacritics() {
        val nawawi = books.first { it.slug == "nawawi40" }
        val pages = IslamicReader.pages(ctx, nawawi)
        // النص مشكّل، والبحث لازم يلاقي الكلمة من غير تشكيل
        assertTrue("بحث «النيات» لازم يلاقي «النِّيَّات»", IslamicReader.search(pages, "النيات").isNotEmpty())
        assertTrue("بحث «إنما الأعمال» لازم يلاقي", IslamicReader.search(pages, "إنما الأعمال").isNotEmpty())
    }
}
