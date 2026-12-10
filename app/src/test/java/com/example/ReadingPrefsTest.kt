package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.more.ReadingPrefs
import com.example.data.mushaf.MushafBookmarkStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReadingPrefsTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Test fun default_is_bigger_than_100_percent() {
        ReadingPrefs.load(app)
        assertTrue(ReadingPrefs.scale > 1.0f)
    }

    @Test fun choice_is_remembered_on_the_device() {
        ReadingPrefs.set(app, ReadingPrefs.STEPS.lastIndex)
        // القراءة من التخزين زي ما بيحصل لما التطبيق يفتح من جديد
        val stored = app.getSharedPreferences("tarteeli_reading", android.content.Context.MODE_PRIVATE).getInt("font_step", -1)
        assertEquals(ReadingPrefs.STEPS.lastIndex, stored)
        ReadingPrefs.set(app, 0)
        assertEquals(0, app.getSharedPreferences("tarteeli_reading", android.content.Context.MODE_PRIVATE).getInt("font_step", -1))
        ReadingPrefs.load(app)
        assertEquals(1.0f, ReadingPrefs.scale, 0.001f)
    }

    @Test fun mushafBookmarkMovesAndCanBeRemoved() {
        val prefs = app.getSharedPreferences("tarteeli_mushaf", Context.MODE_PRIVATE)
        val store = MushafBookmarkStore(prefs)
        assertTrue(store.savedPages().isEmpty())
        store.save(50)
        assertEquals(listOf(50), MushafBookmarkStore(prefs).savedPages())
        store.save(47)
        assertEquals(listOf(47), MushafBookmarkStore(prefs).savedPages())
        store.save(null)
        assertTrue(MushafBookmarkStore(prefs).savedPages().isEmpty())
    }

    @Test fun oldMushafBookmarksStayUntilTheReaderChoosesOne() {
        val prefs = app.getSharedPreferences("tarteeli_mushaf", Context.MODE_PRIVATE)
        val store = MushafBookmarkStore(prefs)
        prefs.edit().putStringSet("page_bookmarks", setOf("92")).apply()
        assertEquals(92, store.savedPages().single())
        val oldPages = setOf("92", "24", "604", "0", "bad")
        prefs.edit().putStringSet("page_bookmarks", oldPages).apply()
        assertEquals(listOf(24, 92, 604), store.savedPages())
        assertEquals(oldPages, prefs.getStringSet("page_bookmarks", emptySet()))
        store.save(24)
        assertEquals(setOf("24"), prefs.getStringSet("page_bookmarks", emptySet()))
    }
}
