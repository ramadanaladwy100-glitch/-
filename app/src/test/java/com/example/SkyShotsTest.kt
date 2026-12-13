package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.example.data.model.PrayerTimeItem
import com.example.data.model.PrayerTimesData
import com.example.ui.components.SkyBackdrop
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** لقطة السماء على مدار اليوم: بتتغيّر تدريجي مع الساعة، مش ست حالات منفصلة. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], qualifiers = "w360dp-h1500dp")
class SkyShotsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun data() = PrayerTimesData(
        fajr = PrayerTimeItem("الفجر", "Fajr", "5:12 ص", 5, 12, iconName = "fajr"),
        sunrise = PrayerTimeItem("الشروق", "Sunrise", "6:30 ص", 6, 30, iconName = "sunrise"),
        dhuhr = PrayerTimeItem("الظهر", "Dhuhr", "12:01 م", 12, 1, iconName = "dhuhr"),
        asr = PrayerTimeItem("العصر", "Asr", "3:05 م", 15, 5, iconName = "asr"),
        maghrib = PrayerTimeItem("المغرب", "Maghrib", "5:38 م", 17, 38, iconName = "maghrib"),
        isha = PrayerTimeItem("العشاء", "Isha", "7:08 م", 19, 8, iconName = "isha"),
        nextPrayerName = "العصر",
        timeRemainingFormatted = "1:24:30",
        hijriDateFormatted = "21 جمادى الآخرة 1448",
        gregorianDateFormatted = "13 ديسمبر 2026",
        locationName = "طنطا، مصر"
    )

    @Test
    fun sky_through_the_day() {
        val d = data()
        val slots = listOf(
            3 * 60f + 30 to "3:30 الفجر",
            5 * 60f + 5 to "قبل الفجر",
            6 * 60f + 10 to "الفجر",
            7 * 60f + 20 to "بعد الشروق",
            12 * 60f to "الظهر",
            15 * 60f + 20 to "العصر",
            17 * 60f + 20 to "المغرب",
            18 * 60f + 30 to "بعد المغرب",
            21 * 60f to "العشاء"
        )
        composeTestRule.setContent {
            MyApplicationTheme {
                Column(Modifier.fillMaxWidth()) {
                    slots.forEach { (minute, label) ->
                        Box(Modifier.fillMaxWidth().height(96.dp)) {
                            SkyBackdrop(d, Modifier.matchParentSize(), minuteOverride = minute)
                            Text(label, color = Color.White, modifier = Modifier.align(Alignment.Center))
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/sky-day.png")
    }
}
