package com.example

import com.example.data.mushaf.MushafResume
import com.example.data.mushaf.MushafResumePlan
import org.junit.Assert.assertEquals
import org.junit.Test

/** قرار متابعة تنزيل المصحف: يكمّل من آخر بايت بدل ما يبدأ من الأول، وما يفضلش فاشل للأبد. */
class MushafResumePlanTest {
    private val total = 66_264_063L

    @Test
    fun continues_from_the_saved_byte_when_the_server_honours_the_range() {
        assertEquals(
            MushafResumePlan.RESUME,
            MushafResume.decide(partBytes = 41_943_040L, totalBytes = total, code = 206, contentRangeStart = 41_943_040L)
        )
    }

    @Test
    fun restarts_when_the_server_sends_the_whole_file_instead_of_the_range() {
        assertEquals(
            MushafResumePlan.RESTART,
            MushafResume.decide(partBytes = 41_943_040L, totalBytes = total, code = 200, contentRangeStart = null)
        )
    }

    @Test
    fun restarts_when_the_server_answers_from_a_different_offset() {
        assertEquals(
            MushafResumePlan.RESTART,
            MushafResume.decide(partBytes = 1_000L, totalBytes = total, code = 206, contentRangeStart = 0L)
        )
    }

    @Test
    fun a_complete_part_file_finishes_instead_of_failing_forever() {
        assertEquals(
            MushafResumePlan.ALREADY_COMPLETE,
            MushafResume.decide(partBytes = total, totalBytes = total, code = 416, contentRangeStart = null)
        )
        assertEquals(
            MushafResumePlan.ALREADY_COMPLETE,
            MushafResume.decide(partBytes = total, totalBytes = total, code = 206, contentRangeStart = null)
        )
    }

    @Test
    fun starts_from_zero_when_nothing_is_saved() {
        assertEquals(
            MushafResumePlan.START,
            MushafResume.decide(partBytes = 0L, totalBytes = 0L, code = 200, contentRangeStart = null)
        )
    }
}
