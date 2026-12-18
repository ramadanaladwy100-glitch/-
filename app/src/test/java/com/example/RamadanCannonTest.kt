package com.example

import com.example.data.ramadan.RamadanReminders
import org.junit.Assert.assertEquals
import org.junit.Test

/** المدفع بيضرب ١٠ ثواني قبل المغرب و٢٠ دقيقة قبل الفجر — حساب نقي بدون جهاز. */
class RamadanCannonTest {

    private val dayStart = 1_800_000_000_000L
    private val maghribMinutes = 17 * 60 + 20   // 17:20
    private val fajrMinutes = 5 * 60 + 10       // 05:10

    @Test
    fun the_iftar_cannon_fires_ten_seconds_before_maghrib() {
        val at = RamadanReminders.cannonFireFor(dayStart, maghribMinutes, fajrMinutes, true)
        assertEquals(dayStart + maghribMinutes * 60_000L - 10_000L, at)
        assertEquals(10_000L, (dayStart + maghribMinutes * 60_000L) - at)
    }

    @Test
    fun the_fajr_cannon_fires_twenty_minutes_before_fajr() {
        val at = RamadanReminders.cannonFireFor(dayStart, maghribMinutes, fajrMinutes, false)
        assertEquals(dayStart + fajrMinutes * 60_000L - 20 * 60_000L, at)
        assertEquals(20 * 60_000L, (dayStart + fajrMinutes * 60_000L) - at)
    }

    @Test
    fun the_two_cannons_use_different_offsets() {
        val iftar = RamadanReminders.cannonFireFor(dayStart, maghribMinutes, fajrMinutes, true)
        val fajr = RamadanReminders.cannonFireFor(dayStart, maghribMinutes, fajrMinutes, false)
        assertEquals(RamadanReminders.CANNON_IFTAR_LEAD_MS, 10_000L)
        assertEquals(RamadanReminders.CANNON_FAJR_LEAD_MS, 20 * 60_000L)
        assert(iftar != fajr)
    }
}
