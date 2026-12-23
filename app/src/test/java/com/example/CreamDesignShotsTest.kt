package com.example

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.example.data.model.PrayerTimeItem
import com.example.data.model.PrayerTimesData
import com.example.ui.components.PrayerTimesCard
import com.example.ui.screens.CreamBackdrop
import com.example.ui.screens.CreamHomeHeader
import com.example.ui.screens.CreamSubLine
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.THEME_CREAM
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** لقطات التصميم الفاتح الجديد: الرئيسية + كارت المواقيت (رأسي وأفقي). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxxhdpi", sdk = [36])
class CreamDesignShotsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setup() {
        System.setProperty("roborazzi.test.record", "true")
        File("build/visual").mkdirs()
    }

    private fun sample(): PrayerTimesData {
        fun item(name: String, time: String, h: Int, m: Int, next: Boolean = false, passed: Boolean = false) =
            PrayerTimeItem(name, name, time, h, m, next, passed, "wb_sunny")
        return PrayerTimesData(
            fajr = item("الفجر", "٥:١٢ ص", 5, 12, passed = true),
            sunrise = item("الشروق", "٦:٣٠ ص", 6, 30, passed = true),
            dhuhr = item("الظهر", "١٢:٠١ م", 12, 1, passed = true),
            asr = item("العصر", "٣:٠٥ م", 15, 5, next = true),
            maghrib = item("المغرب", "٥:٣٨ م", 17, 38),
            isha = item("العشاء", "٧:٠٨ م", 19, 8),
            nextPrayerName = "العصر",
            timeRemainingFormatted = "١:٢٤",
            hijriDateFormatted = "٢١ جمادى الآخرة ١٤٤٨",
            gregorianDateFormatted = "٢٣ ديسمبر ٢٠٢٦",
            locationName = "طنطا، الغربية",
            calculationMethodName = "الهيئة المصرية العامة للمساحة",
            isLiveApi = true
        )
    }

    @Test
    fun cream_home_header_and_prayer_card() {
        composeTestRule.setContent {
            MyApplicationTheme(themeId = THEME_CREAM, darkTheme = false) {
                Box(Modifier.fillMaxSize()) {
                    CreamBackdrop()
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CreamHomeHeader(
                            greeting = "أهلاً يا رمضان",
                            subtitle = "مواقيت الصلاة والقرآن في مكان واحد",
                            isDark = false,
                            onToggleDark = {}
                        )
                        CreamSubLine("٢١ جمادى الآخرة ١٤٤٨")
                        PrayerTimesCard(prayerData = sample(), onOpenSettings = {})
                    }
                }
            }
        }
        composeTestRule.onNodeWithTag("cream_home_header", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("prayer_times_card", useUnmergedTree = true).assertExists()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/cream-1-home-portrait.png")
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land-xxxhdpi", sdk = [36])
    fun cream_home_landscape() {
        composeTestRule.setContent {
            MyApplicationTheme(themeId = THEME_CREAM, darkTheme = false) {
                Box(Modifier.fillMaxSize()) {
                    CreamBackdrop()
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CreamHomeHeader(
                            greeting = "أهلاً يا رمضان",
                            subtitle = "مواقيت الصلاة والقرآن في مكان واحد",
                            isDark = false,
                            onToggleDark = {},
                            compact = true
                        )
                        PrayerTimesCard(prayerData = sample(), onOpenSettings = {})
                    }
                }
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/cream-2-home-landscape.png")
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xxxhdpi", sdk = [36])
    fun cream_prayer_card_narrow_360() {
        composeTestRule.setContent {
            MyApplicationTheme(themeId = THEME_CREAM, darkTheme = false) {
                Box(Modifier.fillMaxSize().padding(12.dp)) {
                    PrayerTimesCard(prayerData = sample(), onOpenSettings = {})
                }
            }
        }
        composeTestRule.onNodeWithTag("cream_alarm_state", useUnmergedTree = true).assertExists()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/cream-4-prayer-card-360.png")
    }

    @Test
    fun cream_prayer_card_only() {
        composeTestRule.setContent {
            MyApplicationTheme(themeId = THEME_CREAM, darkTheme = false) {
                Box(Modifier.fillMaxSize().padding(16.dp)) {
                    PrayerTimesCard(prayerData = sample(), onOpenSettings = {})
                }
            }
        }
        composeTestRule.onNodeWithTag("cream_next_prayer", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("cream_alarm_state", useUnmergedTree = true).assertExists()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/cream-3-prayer-card.png")
    }
}
