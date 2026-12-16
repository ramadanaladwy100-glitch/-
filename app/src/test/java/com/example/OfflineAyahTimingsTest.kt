package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.audio.OfflineAyahTimings
import com.example.data.audio.AyahReciters
import com.example.data.download.KhatmaDownloads
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class OfflineAyahTimingsTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private val sizes get() = KhatmaDownloads(app).sizes

    @Test fun opens_first_middle_and_last_baqara_ayah_for_all_ten_reciters() {
        val index = OfflineAyahTimings.get(app)
        val expect = mapOf(
            "hussary" to listOf(11957000, 7177, 4901620, 11869060),
            "afasy" to listOf(7540000, 6050, 3231680, 7488050),
            "minshawi_murattal" to listOf(8217000, 5193, 3400470, 8149990),
            "abdulbasit_murattal" to listOf(9691000, 5673, 4127340, 9632100),
            "sudais" to listOf(5627000, 2537, 2247870, 5582480),
            "shuraim" to listOf(5222000, 2569, 2214063, 5185276),
            "muaiqly" to listOf(6479000, 4681, 2758900, 6424980),
            "ghamdi" to listOf(7056000, 5500, 2953417, 7002230),
            "hudhaifi" to listOf(8554000, 6441, 3602729, 8326990),
            "ajmy" to listOf(6705000, 5724, 2709310, 6658310)
        )
        assertEquals(expect.keys, sizes.keys)
        expect.forEach { (id, row) ->
            assertNotNull("Reader mapping for $id", AyahReciters.FROM_APP_ID[id])
            val actual = listOf(1,143,286).map { index.startMs(id, 2, it, sizes.getValue(id)[1], row[0]) }
            assertEquals(id, row.drop(1), actual)
        }
    }

    @Test fun accepts_rounding_but_never_seeks_with_wrong_file_or_large_duration_mismatch() {
        val index = OfflineAyahTimings.get(app)
        val bytes = sizes.getValue("afasy")[0]
        assertEquals(12268, index.startMs("afasy", 1, 2, bytes, 51931))
        assertNull(index.startMs("afasy", 1, 2, bytes + 1, 51931))
        assertNull(index.startMs("afasy", 1, 2, bytes, 65000))
        assertNull(index.startMs("unknown", 1, 2, bytes, 51931))
        assertNull(index.startMs("afasy", 1, 8, bytes, 51931))
        val verified = sizes.getValue("muaiqly")[75]
        assertEquals(284670, index.startMs("muaiqly", 76, 31, verified, 300591))
        assertNull(index.startMs("muaiqly", 76, 31, verified, 448583))
    }
}
