package com.example.data.mushaf

import android.content.SharedPreferences

/** The legacy set had no timestamps. Leave multiple old pages alone until the reader chooses one. */
class MushafBookmarkStore(private val prefs: SharedPreferences) {
    private companion object { const val KEY = "page_bookmarks" }

    fun savedPages(): List<Int> = prefs.getStringSet(KEY, emptySet()).orEmpty()
        .mapNotNull { it.toIntOrNull()?.takeIf { page -> page in 1..MadinahSvgPages.PAGES } }
        .distinct()
        .sorted()

    fun save(page: Int?) {
        require(page == null || page in 1..MadinahSvgPages.PAGES)
        val edit = prefs.edit()
        if (page == null) edit.remove(KEY) else edit.putStringSet(KEY, setOf(page.toString()))
        edit.apply()
    }
}
