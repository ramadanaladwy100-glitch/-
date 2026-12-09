package com.example

import android.app.Application
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.RamadanScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TarteeliViewModel
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** لقطات قسم رمضان للتحقق البصري: العدّاد، الإمساكية، الأدعية، ورد الختمة. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxxhdpi", sdk = [36])
class RamadanShotsTest {
    @get:Rule val composeTestRule = createComposeRule()

    @Before fun setup() {
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Africa/Cairo"))
        System.setProperty("roborazzi.test.record", "true")
        File("build/visual").mkdirs()
    }

    private fun shoot(name: String) {
        composeTestRule.waitForIdle()
        Thread.sleep(900)
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/$name")
    }

    @Test fun ramadan_hub() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        com.example.data.quran.QuranSurahTextProvider.init(app)
        val vm = TarteeliViewModel(app)
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { RamadanScreen(vm) {} }
                }
            }
        }
        shoot("ramadan-hub.png")
        composeTestRule.onNodeWithTag("ramadan_imsakiya").performScrollTo()
        shoot("ramadan-imsakiya.png")
        composeTestRule.onNodeWithTag("ramadan_dua").performScrollTo()
        shoot("ramadan-dua.png")
        composeTestRule.onNodeWithTag("ramadan_wird").performScrollTo()
        shoot("ramadan-wird.png")
    }
}
