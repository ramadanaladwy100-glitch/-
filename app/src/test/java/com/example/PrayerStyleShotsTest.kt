package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.PrayerTimeItem
import com.example.data.model.PrayerTimesData
import com.example.ui.components.PrayerStyles
import com.example.ui.components.PrayerTimesCard
import com.example.ui.components.PrayerTimesCardCrescent
import com.example.ui.components.PrayerTimesCardLantern
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** لقطات أشكال كارت مواقيت الصلاة الجديدة (فوانيس وهلال). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxxhdpi", sdk = [36])
class PrayerStyleShotsTest {
    @get:Rule val composeTestRule = createComposeRule()

    @Before fun setup() {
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
            gregorianDateFormatted = "10 ديسمبر 2026",
            locationName = "طنطا، الغربية",
            calculationMethodName = "الهيئة المصرية العامة للمساحة",
            isLiveApi = true
        )
    }

    @Test fun prayer_style_lantern() {
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(color = Color(0xFFF6F2E6)) {
                        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PrayerTimesCardLantern(
                                prayerData = sample(),
                                nextName = "صلاة العصر",
                                remaining = "١:٢٤:٣٠"
                            )
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/prayer-style-lantern.png")
    }

    @Test fun prayer_style_crescent() {
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(color = Color(0xFFF6F2E6)) {
                        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PrayerTimesCardCrescent(
                                prayerData = sample(),
                                nextName = "صلاة العصر",
                                remaining = "١:٢٤:٣٠"
                            )
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/prayer-style-crescent.png")
    }

    private fun checkNarrowCard(style: Int, shot: String) {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        PrayerStyles.set(app, style)
        val location = androidx.compose.runtime.mutableStateOf("المحلة الكبرى (قسم 2) (الموقع التلقائي)")
        val data = sample()
        composeTestRule.setContent {
            MyApplicationTheme {
                val density = LocalDensity.current.density
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalDensity provides Density(density, fontScale = 1.25f)) {
                    Column(Modifier.width(320.dp)) {
                        PrayerTimesCard(data.copy(locationName = location.value), onOpenSettings = {})
                    }
                }
            }
        }
        val card = composeTestRule.onNodeWithTag("prayer_times_card")
        val longBounds = card.getUnclippedBoundsInRoot()
        val longHeight = longBounds.bottom - longBounds.top
        // الفوانيس بقت بترسم نفس كارت الشكل العادي، فزرار الإعدادات بتاعه هو
        val settings = if (style == PrayerStyles.CRESCENT) "prayer_style_settings" else "prayer_settings_icon_button"
        composeTestRule.onNodeWithTag(settings).assertExists()
        if (style != PrayerStyles.CRESCENT) {
            val date = composeTestRule.onNodeWithTag("classic_prayer_hijri_date").getUnclippedBoundsInRoot()
            val dateWidth = date.right - date.left
            val dateHeight = date.bottom - date.top
            assertTrue("Date badge must be horizontal: $date", dateWidth > dateHeight)
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/$shot.png")
        composeTestRule.runOnIdle { location.value = "طنطا" }
        val shortBounds = card.getUnclippedBoundsInRoot()
        val shortHeight = shortBounds.bottom - shortBounds.top
        assertTrue("Long place name must not stretch the card: $shortHeight -> $longHeight",
            longHeight - shortHeight <= 40.dp)
    }

    @Test fun classic_long_location() = checkNarrowCard(PrayerStyles.CLASSIC, "prayer-classic-long-location")
    @Test fun lantern_long_location() = checkNarrowCard(PrayerStyles.LANTERN, "prayer-lantern-long-location")
    @Test fun crescent_long_location() = checkNarrowCard(PrayerStyles.CRESCENT, "prayer-crescent-long-location")
}
