package com.example

import androidx.compose.foundation.layout.Box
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
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.THEME_CREAM
import com.example.ui.theme.THEME_CRIMSON
import com.example.ui.theme.THEME_EMERALD
import com.example.ui.theme.THEME_OTTOMAN
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** قبل/بعد: نفس كارت المواقيت بالثيم القديم (الزمردي) وبالثيم الفاتح الجديد. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxxhdpi", sdk = [36])
class OldThemeShotsTest {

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
    fun old_theme_prayer_card_emerald() {
        composeTestRule.setContent {
            MyApplicationTheme(themeId = THEME_EMERALD, darkTheme = false) {
                Box(Modifier.fillMaxSize().padding(16.dp)) {
                    PrayerTimesCard(prayerData = sample(), onOpenSettings = {})
                }
            }
        }
        composeTestRule.onNodeWithTag("prayer_times_card", useUnmergedTree = true).assertExists()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/old-1-prayer-card-emerald.png")
    }

    @Test
    fun new_theme_prayer_card_cream() {
        composeTestRule.setContent {
            MyApplicationTheme(themeId = THEME_CREAM, darkTheme = false) {
                Box(Modifier.fillMaxSize().padding(16.dp)) {
                    PrayerTimesCard(prayerData = sample(), onOpenSettings = {})
                }
            }
        }
        composeTestRule.onNodeWithTag("prayer_times_card", useUnmergedTree = true).assertExists()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/new-2-prayer-card-cream.png")
    }

    @Test
    fun ottoman_theme_prayer_card() {
        composeTestRule.setContent {
            MyApplicationTheme(themeId = THEME_OTTOMAN, darkTheme = false) {
                Box(Modifier.fillMaxSize().padding(16.dp)) {
                    PrayerTimesCard(prayerData = sample(), onOpenSettings = {})
                }
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/theme-ottoman-card.png")
    }

    @Test
    fun crimson_theme_prayer_card_light() {
        composeTestRule.setContent {
            MyApplicationTheme(themeId = THEME_CRIMSON, darkTheme = false) {
                Box(Modifier.fillMaxSize().padding(16.dp)) {
                    PrayerTimesCard(prayerData = sample(), onOpenSettings = {})
                }
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/theme-crimson-card.png")
    }

    @Test
    fun crimson_theme_prayer_card_dark() {
        composeTestRule.setContent {
            MyApplicationTheme(themeId = THEME_CRIMSON, darkTheme = true) {
                Box(Modifier.fillMaxSize().padding(16.dp)) {
                    PrayerTimesCard(prayerData = sample(), onOpenSettings = {})
                }
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/theme-crimson-card-dark.png")
    }
}
