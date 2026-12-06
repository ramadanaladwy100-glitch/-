package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.more.ReadingPrefs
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
        ReadingPrefs.set(app, 0) // reset in-memory state
        ReadingPrefs.load(app)
        assertEquals(ReadingPrefs.STEPS.lastIndex, ReadingPrefs.step)
        assertEquals(2.0f, ReadingPrefs.scale, 0.001f)
        ReadingPrefs.set(app, 0)
        ReadingPrefs.load(app)
        assertEquals(1.0f, ReadingPrefs.scale, 0.001f)
    }
}
