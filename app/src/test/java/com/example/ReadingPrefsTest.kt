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
        // القراءة من التخزين زي ما بيحصل لما التطبيق يفتح من جديد
        val stored = app.getSharedPreferences("tarteeli_reading", android.content.Context.MODE_PRIVATE).getInt("font_step", -1)
        assertEquals(ReadingPrefs.STEPS.lastIndex, stored)
        ReadingPrefs.set(app, 0)
        assertEquals(0, app.getSharedPreferences("tarteeli_reading", android.content.Context.MODE_PRIVATE).getInt("font_step", -1))
        ReadingPrefs.load(app)
        assertEquals(1.0f, ReadingPrefs.scale, 0.001f)
    }
}
