package com.example

import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.quran.QuranSurahTextProvider
import com.example.ui.screens.PrayerClockScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TarteeliViewModel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** لقطة شاشة الساعة اللي جوه التطبيق. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], qualifiers = RobolectricDeviceQualifiers.Pixel8)
class PrayerClockShotsTest {
    @get:Rule val compose = createComposeRule()
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Before fun setUp() {
        QuranSurahTextProvider.init(app)
        System.setProperty("roborazzi.test.record", "true")
        File("build/visual").mkdirs()
    }

    @Test fun prayer_clock_screen_renders() {
        val vm = TarteeliViewModel(app)
        compose.setContent {
            MyApplicationTheme(darkTheme = true) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { PrayerClockScreen(viewModel = vm, onClose = {}, modifier = Modifier.fillMaxSize()) }
                }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(filePath = "build/visual/prayer-clock.png")
    }
}
