package com.example

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TarteeliViewModel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class GreetingScreenshotTest {
  @org.junit.Before fun enableRecording() { System.setProperty("roborazzi.test.record", "true"); java.io.File("build/visual").mkdirs() }
  @get:Rule val composeTestRule = createComposeRule()
  @Test fun feature_grid_screenshot() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = TarteeliViewModel(app)
    composeTestRule.setContent {
      MyApplicationTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          Surface { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { FeatureGrid(vm, {}) } }
        }
      }
    }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/feature-grid.png")
  }
  @Test fun home_screenshot() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.quran.QuranSurahTextProvider.init(app)
    val vm = TarteeliViewModel(app)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { HomeScreen(vm) } }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/home.png")
  }
  @Test fun recorder_screenshot() {
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { RecorderScreen({}) } }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/recorder.png")
  }
  @Test fun reader_tools_screenshot() {
    val vm = TarteeliViewModel(ApplicationProvider.getApplicationContext<Application>())
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { ReaderToolsScreen(vm, {}) } }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/reader-tools.png")
  }
  @Test fun adhan_alert_screenshot() {
    composeTestRule.setContent { MyApplicationTheme(darkTheme = true) {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface {
        com.example.ui.screens.AdhanAlertContent(
          prayerName = "الظهر",
          prayerTime = "12:27",
          onStop = {}, onPrayedNow = {}, onOpenQibla = {}, onOpenQuran = {}, onOpenSettings = {}
        )
      } }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/adhan-alert.png")
  }
  /** نفس اللي كان بيوصل للتطبيق قبل الإصلاح: نص الإشعار الطويل كان بيتعرض بخط 72 فيطلع ملخبط */
  @Test fun adhan_alert_old_extras_screenshot() {
    composeTestRule.setContent { MyApplicationTheme(darkTheme = true) {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface {
        com.example.ui.screens.AdhanAlertContent(
          prayerName = "حان الآن وقت صلاة الظهر",
          prayerTime = "حيّ على الصلاة، حيّ على الفلاح. قال ﷺ: «الصلاة على وقتها» (متفق عليه)",
          onStop = {}, onPrayedNow = {}, onOpenQibla = {}, onOpenQuran = {}, onOpenSettings = {}
        )
      } }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/adhan-alert-old-extras.png")
  }
  @Test fun adhan_settings_screenshot() {
    val vm = TarteeliViewModel(ApplicationProvider.getApplicationContext<Application>())
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { AdhanScreen(vm) } }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/adhan.png")
  }
  @Config(sdk = [28])
  @Test fun mushaf_screenshot() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.quran.QuranSurahTextProvider.init(app)
    java.io.File(app.filesDir, "madinah_svg").mkdirs()
    java.io.File("/tmp/madinah/050.svg").copyTo(java.io.File(app.filesDir, "madinah_svg/050.svg"), overwrite = true)
    app.getSharedPreferences("tarteeli_mushaf", android.content.Context.MODE_PRIVATE).edit().putInt("last_page", 50).apply()
    val manager = com.example.data.mushaf.MushafPdfManager(app)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { com.example.ui.components.MushafPdfViewer(manager) } }
    } }
    composeTestRule.waitForIdle()
    Thread.sleep(3000)
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/mushaf.png")
  }
  @Config(sdk = [28])
  @org.junit.Ignore("Robolectric never reaches idle with the search dialog open (AppNotIdleException); needs a device screenshot")
  @Test fun mushaf_search_screenshot() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.quran.QuranSurahTextProvider.init(app)
    java.io.File(app.filesDir, "madinah_svg").mkdirs()
    java.io.File("/tmp/madinah/050.svg").copyTo(java.io.File(app.filesDir, "madinah_svg/050.svg"), overwrite = true)
    app.getSharedPreferences("tarteeli_mushaf", android.content.Context.MODE_PRIVATE).edit().putInt("last_page", 50).apply()
    val manager = com.example.data.mushaf.MushafPdfManager(app)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { com.example.ui.components.MushafPdfViewer(manager) } }
    } }
    composeTestRule.waitForIdle()
    Thread.sleep(2000)
    composeTestRule.onNodeWithTag("mushaf_menu_بحث").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mushaf_search_field").performTextInput("الرحمن")
    Thread.sleep(6000)
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/mushaf-search.png")
  }
  @Test fun home_dark_screenshot() {
    val vm = TarteeliViewModel(ApplicationProvider.getApplicationContext<Application>())
    composeTestRule.setContent { MyApplicationTheme(darkTheme = true) {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { com.example.ui.screens.HomeScreen(viewModel = vm) } }
    } }
    composeTestRule.waitForIdle()
    Thread.sleep(1500)
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/home-dark.png")
  }
  @Config(sdk = [28])
  @Test fun mushaf_night_screenshot() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.quran.QuranSurahTextProvider.init(app)
    java.io.File(app.filesDir, "madinah_svg").mkdirs()
    java.io.File("/tmp/madinah/050.svg").copyTo(java.io.File(app.filesDir, "madinah_svg/050.svg"), overwrite = true)
    app.getSharedPreferences("tarteeli_mushaf", android.content.Context.MODE_PRIVATE).edit().putInt("last_page", 50).putBoolean("night_mode", true).apply()
    val manager = com.example.data.mushaf.MushafPdfManager(app)
    composeTestRule.setContent { MyApplicationTheme(darkTheme = true) {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { com.example.ui.components.MushafPdfViewer(manager) } }
    } }
    composeTestRule.waitForIdle()
    Thread.sleep(3000)
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/mushaf-night.png")
  }
  @Test fun mushaf_text_screenshot() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.quran.QuranSurahTextProvider.init(app)
    val page = com.example.data.quran.QuranSurahTextProvider.getPage(3)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface {
        com.example.ui.components.QuranBookPageView(
          page = page,
          readingMode = com.example.ui.theme.QuranReadingMode.LIGHT,
          fontSizeSp = 20f,
          onAyahClick = {},
          highlightAyahGlobal = page.ayahs.getOrNull(1)?.globalNumber
        )
      } }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/mushaf-text.png")
  }
  @Config(sdk = [28])
  @Test fun mushaf_text_screen_screenshot() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.quran.QuranSurahTextProvider.init(app)
    java.io.File(app.filesDir, "madinah_svg").mkdirs()
    java.io.File("/tmp/madinah/050.svg").copyTo(java.io.File(app.filesDir, "madinah_svg/050.svg"), overwrite = true)
    app.getSharedPreferences("tarteeli_mushaf", android.content.Context.MODE_PRIVATE).edit().putInt("last_page", 50).apply()
    val vm = TarteeliViewModel(app)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { com.example.ui.screens.QuranScreen(vm) } }
    } }
    composeTestRule.waitForIdle()
    Thread.sleep(2500)
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/mushaf-fullpage.png")
  }
  @Test fun tasbeeh_screenshot() {
    val preset = com.example.data.model.TasbeehPreset(
      "la_ilaha_illallah",
      "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
      "أفضل الذكر",
      33
    )
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { Column {
        com.example.ui.components.InteractiveTasbeehWidget(currentCount = 5, preset = preset, onTap = {}, onReset = {})
      } } }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/tasbeeh.png")
  }
  @Test fun salawat_picker_screenshot() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.notifications.SalawatPrefs.setEnabled(app, true)
    com.example.data.notifications.SalawatPrefs.setSoundMode(app, com.example.data.notifications.SalawatPrefs.SOUND_DEFAULT)
    composeTestRule.setContent {
      MyApplicationTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          Surface { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { com.example.ui.components.SalawatSettingsCard() } }
        }
      }
    }
    composeTestRule.onNodeWithTag("salawat_expand").performClick()
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/salawat-picker.png")
  }

  @Test fun today_board_screenshot() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = TarteeliViewModel(app)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { TodayBoardCard(vm) } } }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/today-board.png")
  }
  @Test fun azkar_screenshot() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = TarteeliViewModel(app)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { AzkarScreen(vm) } }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/azkar.png")
  }

  @Test fun calendar_screenshot() {
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { HijriCalendarScreen({}) } }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/calendar.png")
  }
}
