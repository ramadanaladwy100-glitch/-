package com.example

import android.app.Application
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.AzkarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.WidgetInfoScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TarteeliViewModel
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * لقطات بعرض ١٤٤٠ بكسل للاستخدام في الفيديو التعريفي — نفس واجهات التطبيق الحقيقية، بدون إطار جهاز.
 * ٣٦٠×٨٠٠ dp بكثافة xxxhdpi = ١٤٤٠×٣٢٠٠ بكسل.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxxhdpi", sdk = [36])
class PromoShotsTest {
  @org.junit.Before fun enableRecording() {
    System.setProperty("roborazzi.test.record", "true")
    java.io.File("build/visual").mkdirs()
  }
  @get:Rule val composeTestRule = createComposeRule()

  @Test fun promo_home() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.quran.QuranSurahTextProvider.init(app)
    val vm = TarteeliViewModel(app)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { HomeScreen(vm) } }
    } }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/promo-home.png")
  }

  @Config(sdk = [28])
  @Test fun promo_mushaf() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.quran.QuranSurahTextProvider.init(app)
    java.io.File(app.filesDir, "madinah_svg").mkdirs()
    try {
      java.io.File("/tmp/madinah/050.svg").copyTo(java.io.File(app.filesDir, "madinah_svg/050.svg"), overwrite = true)
    } catch (_: Throwable) {}
    app.getSharedPreferences("tarteeli_mushaf", android.content.Context.MODE_PRIVATE).edit().putInt("last_page", 50).apply()
    val manager = com.example.data.mushaf.MushafPdfManager(app)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { com.example.ui.components.MushafPdfViewer(manager) } }
    } }
    composeTestRule.waitForIdle()
    Thread.sleep(3000)
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/promo-mushaf.png")
  }

  @Test fun promo_azkar() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = TarteeliViewModel(app)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { AzkarScreen(vm) } }
    } }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/promo-azkar.png")
  }

  @Test fun promo_widgets() {
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { WidgetInfoScreen({}) } }
    } }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/promo-widgets.png")
  }
}
