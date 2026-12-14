package com.example

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performScrollToNode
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
  /** كل المؤذنين لازم يظهروا في القائمة، وفيهم «أذان المسجد النبوي» (المدينة) */
  @Test fun adhan_voice_list_has_every_voice() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.notifications.NotificationPrefs.setVoice(app, "egypt")
    val vm = TarteeliViewModel(app)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { AdhanScreen(vm) } }
    } }
    composeTestRule.waitForIdle()
    try {
      composeTestRule.onNode(androidx.compose.ui.test.hasScrollAction())
        .performScrollToNode(androidx.compose.ui.test.hasTestTag("voice_row_madinah"))
    } catch (_: Throwable) { }
    composeTestRule.onNodeWithTag("voice_row_madinah").assertExists()
    composeTestRule.onNodeWithTag("voice_row_makkah").assertExists()
    composeTestRule.onNodeWithTag("voice_row_alimulla").assertExists()
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/adhan-voices.png")
  }

  @Test fun adhan_per_prayer_screenshot() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.notifications.NotificationPrefs.setVoice(app, "egypt")
    com.example.data.notifications.NotificationPrefs.setPerPrayerVoiceEnabled(app, true)
    com.example.data.notifications.NotificationPrefs.setPrayerVoice(app, 0, "tobar")
    com.example.data.notifications.NotificationPrefs.setPrayerVoice(app, 4, "madinah")
    val vm = TarteeliViewModel(app)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { AdhanScreen(vm) } }
    } }
    composeTestRule.waitForIdle()
    try {
      composeTestRule.onNode(androidx.compose.ui.test.hasScrollAction())
        .performScrollToNode(androidx.compose.ui.test.hasTestTag("per_prayer_voice_switch"))
    } catch (_: Throwable) { }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/adhan-per-prayer.png")
    com.example.data.notifications.NotificationPrefs.setPerPrayerVoiceEnabled(app, false)
    com.example.data.notifications.NotificationPrefs.clearPrayerVoice(app, 0)
    com.example.data.notifications.NotificationPrefs.clearPrayerVoice(app, 4)
    com.example.data.notifications.NotificationPrefs.setVoice(app, "egypt")
  }
  @Config(sdk = [28])
  @Test fun mushaf_screenshot() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.quran.QuranSurahTextProvider.init(app)
    java.io.File(app.filesDir, "madinah_svg").mkdirs()
    for (page in 92..96) {
      val name = "%03d.svg".format(java.util.Locale.ROOT, page)
      java.io.File("/tmp/madinah/$name").copyTo(java.io.File(app.filesDir, "madinah_svg/$name"), overwrite = true)
    }
    app.getSharedPreferences("tarteeli_mushaf", android.content.Context.MODE_PRIVATE).edit().putInt("last_page", 94).putBoolean("download_prompt_seen", true).apply()
    val manager = com.example.data.mushaf.MushafPdfManager(app)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { com.example.ui.components.MushafPdfViewer(manager) } }
    } }
    composeTestRule.waitForIdle()
    Thread.sleep(3000)
    composeTestRule.onNodeWithTag("mushaf_bottom_menu").assertExists()
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/mushaf-359-page94-toolbar-shown.png")
    composeTestRule.onRoot().performTouchInput {
      click(androidx.compose.ui.geometry.Offset(center.x, center.y * 0.6f))
    }
    // A single tap is delivered after the double-tap timeout.
    composeTestRule.mainClock.advanceTimeBy(1000)
    Thread.sleep(700)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mushaf_bottom_menu").assertDoesNotExist()
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/mushaf-359-page94-toolbar-hidden.png")
  }
  @Config(sdk = [28])
  @Test fun mushaf_bookmark_ribbon_moves_to_the_new_page() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.quran.QuranSurahTextProvider.init(app)
    val cache = java.io.File(app.filesDir, "madinah_svg").apply { mkdirs() }
    // Keep the test offline: the real fixture pages also stand in for prefetched neighbors.
    for (page in (21..25) + (49..53)) {
      val fixture = if (page < 30) "022" else "050"
      java.io.File("/tmp/madinah/$fixture.svg").copyTo(java.io.File(cache, "%03d.svg".format(java.util.Locale.ROOT, page)), overwrite = true)
    }
    val prefs = app.getSharedPreferences("tarteeli_mushaf", android.content.Context.MODE_PRIVATE)
    prefs.edit().putInt("last_page", 50).putBoolean("download_prompt_seen", true).remove("page_bookmarks").apply()
    val requestedPage = androidx.compose.runtime.mutableIntStateOf(50)
    val manager = com.example.data.mushaf.MushafPdfManager(app)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface { com.example.ui.components.MushafPdfViewer(manager, jumpToPage = requestedPage.intValue) }
      }
    } }
    composeTestRule.waitForIdle()
    composeTestRule.mainClock.advanceTimeBy(1_500)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mushaf_menu_إضافة علامة").performClick()
    composeTestRule.onNodeWithTag("mushaf_bookmark_ribbon").assertExists()
    composeTestRule.runOnIdle { requestedPage.intValue = 22 }
    composeTestRule.onNodeWithTag("mushaf_bookmark_ribbon").assertDoesNotExist()
    composeTestRule.waitForIdle()
    composeTestRule.mainClock.advanceTimeBy(1_500)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mushaf_menu_إضافة علامة").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mushaf_bookmark_ribbon").assertExists()
    Thread.sleep(2500)
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/mushaf-bookmark.png")
    composeTestRule.runOnIdle { requestedPage.intValue = 50 }
    composeTestRule.onNodeWithTag("mushaf_bookmark_ribbon").assertDoesNotExist()
    org.junit.Assert.assertEquals(setOf("22"), prefs.getStringSet("page_bookmarks", emptySet()))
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
  // ===== round 3: العد التنازلي وكاشف التنبيهات اللي فاتت =====

  @Test fun round3_board_countdown() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val now = System.currentTimeMillis()
    val morning = com.example.data.notifications.AlarmClock.remKey(com.example.data.more.MoreStore.K_MORNING)
    val evening = com.example.data.notifications.AlarmClock.remKey(com.example.data.more.MoreStore.K_EVENING)
    com.example.data.more.MoreStore.setRemEnabled(app, com.example.data.more.MoreStore.K_MORNING, true)
    com.example.data.notifications.AlarmClock.set(app, morning, now + (2 * 3600 + 15 * 60 + 30) * 1000L)
    // المساء شغال بس مفيش منبه متسجل، عشان نشوف الحالة الصريحة
    com.example.data.more.MoreStore.setRemEnabled(app, com.example.data.more.MoreStore.K_EVENING, true)
    com.example.data.notifications.AlarmClock.clear(app, evening)
    val vm = TarteeliViewModel(app)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { TodayBoardCard(vm) } }
      }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round3-board-countdown.png")
  }

  @Test fun round3_miss_card() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val morning = com.example.data.notifications.AlarmClock.remKey(com.example.data.more.MoreStore.K_MORNING)
    val past = java.util.Calendar.getInstance().apply {
      set(java.util.Calendar.HOUR_OF_DAY, 5)
      set(java.util.Calendar.MINUTE, 30)
      set(java.util.Calendar.SECOND, 0)
    }.timeInMillis
    com.example.data.notifications.AlarmClock.set(app, morning, past)
    com.example.data.notifications.AlarmClock.noteMiss(app, morning)
    val adhan = com.example.data.notifications.AlarmClock.adhanKey(1)
    com.example.data.notifications.AlarmClock.set(app, adhan, System.currentTimeMillis() - 90 * 60 * 1000L)
    com.example.data.notifications.AlarmClock.noteMiss(app, adhan)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface { Column(Modifier.fillMaxWidth().padding(16.dp)) { com.example.ui.components.AlarmMissCard() } }
      }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round3-miss-card.png")
  }

  @Test fun round3_prayer_countdown() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val now = java.util.Calendar.getInstance()
    fun item(ar: String, en: String, offset: Int): com.example.data.model.PrayerTimeItem {
      val c = (now.clone() as java.util.Calendar).apply { add(java.util.Calendar.MINUTE, offset) }
      val h = c.get(java.util.Calendar.HOUR_OF_DAY)
      val m = c.get(java.util.Calendar.MINUTE)
      val h12 = if (h % 12 == 0) 12 else h % 12
      return com.example.data.model.PrayerTimeItem(ar, en, "$h12:${if (m < 10) "0$m" else "$m"}", h, m, false, offset < 0, "")
    }
    val data = com.example.data.model.PrayerTimesData(
      fajr = item("الفجر", "Fajr", -420),
      sunrise = item("الشروق", "Sunrise", -300),
      dhuhr = item("الظهر", "Dhuhr", 102),
      asr = item("العصر", "Asr", 300),
      maghrib = item("المغرب", "Maghrib", 420),
      isha = item("العشاء", "Isha", 540),
      nextPrayerName = "الظهر",
      timeRemainingFormatted = "1:42",
      hijriDateFormatted = "26 جمادى الآخرة 1447",
      gregorianDateFormatted = "6 ديسمبر 2026",
      locationName = "القاهرة، مصر"
    )
    val dhuhrAt = (now.clone() as java.util.Calendar).apply {
      add(java.util.Calendar.MINUTE, 102)
      set(java.util.Calendar.SECOND, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    com.example.data.notifications.AlarmClock.set(app, com.example.data.notifications.AlarmClock.adhanKey(1), dhuhrAt)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface { Column(Modifier.fillMaxWidth().padding(16.dp)) { com.example.ui.components.PrayerTimesCard(data) } }
      }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round3-prayer-countdown.png")
  }

  @Test fun round3_qibla() {
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface { QiblaCompassScreen(30.0444, 31.2357, "القاهرة، مصر", {}) }
      }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round3-qibla.png")
  }
  @Test fun round3_salawat_countdown() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.notifications.SalawatPrefs.setEnabled(app, true)
    com.example.data.notifications.SalawatPrefs.setIntervalMinutes(app, 60)
    com.example.data.notifications.SalawatPrefs.setSoundMode(app, com.example.data.notifications.SalawatPrefs.SOUND_DEFAULT)
    com.example.data.notifications.AlarmClock.set(
      app,
      com.example.data.notifications.AlarmClock.K_SALAWAT,
      System.currentTimeMillis() + (1 * 3600 + 5 * 60 + 42) * 1000L
    )
    composeTestRule.setContent {
      MyApplicationTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          Surface { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { com.example.ui.components.SalawatSettingsCard() } }
        }
      }
    }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round3-salawat-countdown.png")
  }
  @Test fun round4_lectures_ottoman() {
    composeTestRule.setContent { MyApplicationTheme(themeId = "ottoman") {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { LecturesScreen({}) } }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round4-lectures-ottoman.png")
  }
  @Test fun round4_home_ottoman() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.quran.QuranSurahTextProvider.init(app)
    val vm = TarteeliViewModel(app)
    vm.setAppTheme("ottoman")
    composeTestRule.setContent { MyApplicationTheme(themeId = "ottoman") {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { HomeScreen(vm) } }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round4-home-ottoman.png")
  }
  @Test fun round4_home_green() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.quran.QuranSurahTextProvider.init(app)
    val vm = TarteeliViewModel(app)
    composeTestRule.setContent { MyApplicationTheme(themeId = "green") {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { HomeScreen(vm) } }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round4-home-green.png")
  }
  @Test fun round4_tafsir_sheet() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.quran.QuranSurahTextProvider.init(app)
    val ayah = com.example.data.quran.QuranSurahTextProvider.getAyahsForSurah(2)[254]
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        com.example.ui.components.TafsirBottomSheet(ayah, {}, {}, {})
      }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round4-tafsir.png")
  }
  @Test fun round5_ottoman_light() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.quran.QuranSurahTextProvider.init(app)
    val vm = TarteeliViewModel(app)
    composeTestRule.setContent { MyApplicationTheme(darkTheme = false, themeId = "ottoman") {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { HomeScreen(vm) } }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round5-ottoman-light.png")
  }
  @Test fun round5_ottoman_dark() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.quran.QuranSurahTextProvider.init(app)
    val vm = TarteeliViewModel(app)
    composeTestRule.setContent { MyApplicationTheme(darkTheme = true, themeId = "ottoman") {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { HomeScreen(vm) } }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round5-ottoman-dark.png")
  }
  @Test fun round5_green_dark() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.quran.QuranSurahTextProvider.init(app)
    val vm = TarteeliViewModel(app)
    composeTestRule.setContent { MyApplicationTheme(darkTheme = true, themeId = "green") {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { HomeScreen(vm) } }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round5-green-dark.png")
  }
  @Test fun round6_quran_pdf_tafsir_button() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.data.quran.QuranSurahTextProvider.init(app)
    try {
      java.io.File(app.filesDir, "madinah_svg").mkdirs()
      java.io.File("/tmp/madinah/050.svg").copyTo(java.io.File(app.filesDir, "madinah_svg/050.svg"), overwrite = true)
    } catch (_: Throwable) {}
    app.getSharedPreferences("tarteeli_mushaf", android.content.Context.MODE_PRIVATE).edit().putInt("last_page", 50).apply()
    val vm = TarteeliViewModel(app)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface { com.example.ui.screens.QuranScreen(vm) } }
    } }
    composeTestRule.waitForIdle()
    Thread.sleep(3000)
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round6-quran-pdf.png")
  }
  @Test fun round7_salawat_medallion() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface { Column(Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
          com.example.ui.components.SalawatMedallionButton()
          com.example.ui.components.SalawatMedallionButton(diameter = 96.dp)
        } }
      }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round7-salawat-medallion.png")
  }
  @Test fun round7_feature_grid_glyph() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = TarteeliViewModel(app)
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { FeatureGrid(vm, {}) } }
      }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round7-feature-grid.png")
  }
  @Test fun round8_salawat_screen() {
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface { com.example.ui.screens.SalawatScreen({}) }
      }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round8-salawat.png")
  }
  @Test fun round9_widgets_screen() {
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface { com.example.ui.screens.WidgetInfoScreen({}) }
      }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round9-widgets.png")
  }
  @Test fun round8_tasbih_medallion() {
    composeTestRule.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
          com.example.ui.components.InteractiveTasbeehWidget(
            currentCount = 7,
            preset = com.example.data.model.TasbeehPreset("s1", "سبحان الله وبحمده", "من أذكار الصباح والمساء"),
            onTap = {},
            onReset = {}
          )
        } }
      }
    } }
    composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/round8-tasbih.png")
  }
}
