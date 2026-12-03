package com.example

import com.example.data.update.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The public build's version file parsing: what counts as a newer build, and what is rejected. */
@RunWith(RobolectricTestRunner::class)
class UpdateCheckTest {

    private val json =
        """{"versionCode":191,"versionName":"2.0","url":"https://github.com/ramadanaladwy100-glitch/tarteeli-downloads/releases/latest/download/Tarteeli.apk","notes":"تنزيلات جديدة","sizeMb":46}"""

    @Test
    fun newerVersionIsReported() {
        val info = UpdateChecker.parse(json, 190)
        assertEquals(191, info?.versionCode)
        assertEquals(46, info?.sizeMb)
        assertEquals("تنزيلات جديدة", info?.notes)
        assertEquals(true, info?.url?.startsWith("https://"))
    }

    @Test
    fun sameOrOlderVersionIsIgnored() {
        assertNull(UpdateChecker.parse(json, 191))
        assertNull(UpdateChecker.parse(json, 200))
    }

    @Test
    fun brokenOrUnsafePayloadIsIgnored() {
        assertNull(UpdateChecker.parse("not json", 100))
        assertNull(UpdateChecker.parse("", 100))
        assertNull(UpdateChecker.parse("""{"versionCode":200,"url":"http://insecure.example/x.apk"}""", 100))
        assertNull(UpdateChecker.parse("""{"versionCode":200,"url":""}""", 100))
    }
}
