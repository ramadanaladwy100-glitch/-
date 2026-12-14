package com.example

import com.example.data.download.missingSurahs
import org.junit.Assert.assertEquals
import org.junit.Test

class KhatmaDownloadPlanTest {
    @Test fun downloadsInOrderAndSkipsCompletedFiles() {
        assertEquals((1..114).toList(), missingSurahs { false })
        assertEquals(listOf(3, 87, 114), missingSurahs { it !in setOf(3, 87, 114) })
        assertEquals(emptyList<Int>(), missingSurahs { true })
    }
}
