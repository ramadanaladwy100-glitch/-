package com.example

import com.example.ui.components.quarterFraction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** الكسر في المربع الأسود بأبسط صورة: 1/4 و1/2 و3/4، وبداية الحزب من غير كسر. */
class RubFractionTest {
    @Test fun fractions_are_in_lowest_terms() {
        assertEquals(1 to 4, quarterFraction(1))
        assertEquals(1 to 2, quarterFraction(2))
        assertEquals(3 to 4, quarterFraction(3))
        assertNull(quarterFraction(0))
        assertNull(quarterFraction(4))
    }
}
