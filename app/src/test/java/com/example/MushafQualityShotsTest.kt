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
import com.example.data.more.PageQualityPrefs
import com.example.data.mushaf.MushafPdfManager
import com.example.ui.components.MushafPdfViewer
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** لقطتين لنفس الصفحة: جودة عادية وجودة عالية — للمقارنة بالعين. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], qualifiers = "w360dp-h780dp")
class MushafQualityShotsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun shoot(high: Boolean, file: String) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        com.example.data.quran.QuranSurahTextProvider.init(app)
        val cache = File(app.filesDir, "madinah_svg").apply { mkdirs() }
        for (page in 49..53) {
            File("/tmp/madinah/050.svg").copyTo(File(cache, "%03d.svg".format(java.util.Locale.ROOT, page)), overwrite = true)
        }
        app.getSharedPreferences("tarteeli_mushaf", android.content.Context.MODE_PRIVATE)
            .edit().putInt("last_page", 50).putBoolean("download_prompt_seen", true).apply()
        PageQualityPrefs.set(app, high)
        val manager = MushafPdfManager(app)
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { MushafPdfViewer(manager, modifier = Modifier.fillMaxSize()) }
                }
            }
        }
        composeTestRule.waitForIdle()
        Thread.sleep(2500)
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/$file.png")
    }

    @Test fun page_quality_normal() = shoot(false, "mushaf-quality-normal")
    @Test fun page_quality_high() = shoot(true, "mushaf-quality-high")
}
