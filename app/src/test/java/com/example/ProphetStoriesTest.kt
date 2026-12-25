package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.qisas.ProphetStories
import com.example.data.qisas.ProphetStory
import com.example.ui.screens.ReaderBlock
import com.example.ui.screens.buildProphetPages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * قصص الأنبياء: المادة الـ٢٥ موجودة جوه التطبيق، مقروءة صح، وبترتّب زمنيًا،
 * وكل قصة بتتحوّل لصفحات القارئ (آيات في إطار + أحاديث + دروس).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProphetStoriesTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun all_twenty_five_stories_load_in_order() {
        ProphetStories.clearCache()
        val all = ProphetStories.all(ctx)
        assertEquals("عدد قصص الأنبياء لازم يكون ٢٥", 25, all.size)
        assertEquals("الترتيب الزمني", (1..25).toList(), all.map { it.order })
        assertEquals("مفيش تكرار", 25, all.map { it.id }.toSet().size)
        all.forEach {
            assertTrue("اسم فاضي في ${it.id}", it.name.isNotBlank())
            assertTrue("مقدمة فاضية في ${it.id}", it.intro.isNotBlank())
            assertTrue("مفيش فصول في ${it.id}", it.chapters.isNotEmpty())
            assertTrue("مفيش دروس في ${it.id}", it.lessons.isNotEmpty())
        }
    }

    @Test
    fun every_chapter_has_a_title_and_content() {
        ProphetStories.clearCache()
        ProphetStories.all(ctx).forEach { story ->
            story.chapters.forEach { ch ->
                assertTrue("فصل بلا عنوان في ${story.id}", ch.title.isNotBlank())
                assertTrue(
                    "فصل فاضي في ${story.id} #${ch.number}",
                    ch.paragraphs.isNotEmpty() || ch.verses.isNotEmpty() || ch.hadiths.isNotEmpty()
                )
                ch.verses.forEach {
                    assertTrue("آية بلا نص في ${story.id}", it.text.isNotBlank())
                    assertTrue("آية بلا اسم سورة في ${story.id}", it.surahName.isNotBlank())
                    assertTrue("آية برقم غلط في ${story.id}", it.ayah > 0)
                }
                ch.hadiths.forEach {
                    assertTrue("حديث بلا متن في ${story.id}", it.text.isNotBlank())
                    assertTrue("حديث بلا كتاب في ${story.id}", it.book.isNotBlank())
                }
            }
        }
    }

    @Test
    fun known_stories_have_their_numbers() {
        ProphetStories.clearCache()
        val yusuf = ProphetStories.byId(ctx, "yusuf")
        assertNotNull(yusuf)
        assertEquals("يوسف عليه السلام", yusuf!!.name)
        assertEquals(13, yusuf.chapters.size)
        assertTrue("آيات يوسف", yusuf.verseCount >= 100)
        assertTrue("أحاديث يوسف", yusuf.hadithCount >= 2)

        val muhammad = ProphetStories.byId(ctx, "muhammad")
        assertNotNull(muhammad)
        assertEquals(25, muhammad!!.order)
        assertTrue("آيات السيرة", muhammad.verseCount >= 90)
    }

    @Test
    fun limited_material_stories_are_marked() {
        ProphetStories.clearCache()
        val limited = ProphetStories.all(ctx).filter { it.limitedMaterial }.map { it.id }.toSet()
        assertEquals(
            "اللي مادته قليلة: إدريس، إسحاق، ذو الكفل، إلياس، اليسع",
            setOf("idris", "ishaq", "dhulkifl", "ilyas", "alyasa"),
            limited
        )
    }

    @Test
    fun pages_carry_verse_frames_hadiths_and_lessons() {
        ProphetStories.clearCache()
        val musa = ProphetStories.byId(ctx, "musa")!!
        val pages = buildProphetPages(musa)
        assertEquals("صفحة لكل فصل + مقدمة + دروس", musa.chapters.size + 2, pages.size)
        assertEquals("المقدمة", pages.first().title)
        assertEquals("الدروس المستفادة", pages.last().title)

        val verses = pages.flatMap { it.blocks }.filterIsInstance<ReaderBlock.Verse>()
        assertTrue("الآيات ظاهرة كإطارات (${verses.size} من ${musa.verseCount})", verses.size >= musa.verseCount - 3)
        assertTrue("كل آية ليها نص", verses.all { it.text.isNotBlank() })
        assertTrue(
            "الآية اللي معاها مرجع لازم يبان اسمها ورقمها",
            verses.filter { it.ayah > 0 }.all { it.surahName.isNotBlank() }
        )
        assertTrue("أغلب الآيات معاها مرجع السورة", verses.count { it.ayah > 0 } >= verses.size - 5)

        val hadiths = pages.flatMap { it.blocks }.filterIsInstance<ReaderBlock.Hadith>()
        assertEquals("كل الأحاديث ظاهرة بمصدرها", musa.hadithCount, hadiths.size)
        assertTrue("الحديث بمصدره", hadiths.all { it.book.isNotBlank() && it.number > 0 })

        val lessons = pages.last().blocks.filterIsInstance<ReaderBlock.Para>()
            .filter { it.text.firstOrNull()?.isDigit() == true }
        assertEquals("كل الدروس في صفحة الدروس", musa.lessons.size, lessons.size)

        // البحث بيلاقي كلمة من غير تشكيل
        val hit = com.example.data.islamiclib.IslamicReader.search(
            pages.map { com.example.data.islamiclib.LibPage(it.index, it.title, it.plain) },
            "فرعون"
        )
        assertTrue("البحث جوه القصة", hit.isNotEmpty())
    }

    @Test
    fun limited_story_says_so_in_the_intro_page() {
        ProphetStories.clearCache()
        val dhulkifl: ProphetStory = ProphetStories.byId(ctx, "dhulkifl")!!
        val intro = buildProphetPages(dhulkifl).first()
        val text = intro.blocks.filterIsInstance<ReaderBlock.Para>().joinToString(" ") { it.text }
        assertTrue("المادة الثابتة قليلة", text.contains("المادة الثابتة"))
    }
}
