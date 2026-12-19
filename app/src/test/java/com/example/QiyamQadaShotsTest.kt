package com.example

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import com.example.data.more.QadaStore
import com.example.data.notifications.QiyamPrefs
import com.example.data.notifications.QiyamReminder
import com.example.ui.screens.QadaScreen
import com.example.ui.screens.QiyamScreen
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Calendar

/** منبه قيام الليل وعدّاد القضاء: حساب الثلث الأخير، الثبات بعد القفل، ولقطات على 360dp. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xhdpi")
class QiyamQadaShotsTest {
    @get:Rule val composeTestRule = createComposeRule()

    @Before fun setup() {
        System.setProperty("roborazzi.test.record", "true")
        File("build/visual").mkdirs()
    }

    private fun dayStart(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun last_third_starts_after_two_thirds_of_the_night() {
        val start = dayStart()
        val plan = QiyamReminder.nightPlan(start, ishaMinutes = 19 * 60, fajrNextMinutes = 5 * 60)
        val nightMs = plan.fajrAt - plan.ishaAt
        assertEquals("العشاء ٧:٠٠ بالظبط", 19 * 60 * 60_000L, plan.ishaAt - start)
        assertEquals("الفجر ٥:٠٠ تاني يوم", 24 * 60 * 60_000L + 5 * 60 * 60_000L, plan.fajrAt - start)
        assertEquals("الليل ١٠ ساعات", 10 * 60 * 60_000L, nightMs)
        assertEquals("الثلث الأخير بعد تلتين الليل", nightMs * 2 / 3, plan.lastThirdAt - plan.ishaAt)
        assertEquals("الباقي من الليل تلت", nightMs / 3, plan.fajrAt - plan.lastThirdAt)
        // ٧:٠٠ + ٦ س ٤٠ = ١:٤٠ ص
        val cal = Calendar.getInstance().apply { timeInMillis = plan.lastThirdAt }
        assertEquals(1, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(40, cal.get(Calendar.MINUTE))
    }

    @Test
    fun qada_counts_stay_after_restart_and_app_update() {
        val ctx = RuntimeEnvironment.getApplication()
        QadaStore.setCount(ctx, QadaStore.FASTING, 7)
        QadaStore.setCount(ctx, "fajr", 12)
        QadaStore.setCount(ctx, "isha", 2)
        QadaStore.markDone(ctx, "asr")

        // قراءة جديدة من التخزين (زي ما بيحصل بعد ما التطبيق يتقفل ويتفتح، أو بعد تحديث)
        assertEquals(7, QadaStore.count(ctx, QadaStore.FASTING))
        assertEquals(12, QadaStore.count(ctx, "fajr"))
        assertTrue(QadaStore.done(ctx, "asr"))
        assertEquals(0, QadaStore.count(ctx, "asr"))
        assertEquals(21, QadaStore.total(ctx))

        QadaStore.add(ctx, "fajr", -1)
        assertEquals(11, QadaStore.count(ctx, "fajr"))
        QadaStore.add(ctx, "fajr", 1)
        assertEquals(12, QadaStore.count(ctx, "fajr"))
        // مينفعش ينزل تحت الصفر
        repeat(20) { QadaStore.add(ctx, "isha", -1) }
        assertEquals(0, QadaStore.count(ctx, "isha"))
        assertTrue(File(ctx.filesDir.parentFile, "shared_prefs/tarteeli_qada.xml").exists())
    }

    @Test
    fun qiyam_screen_shot_360dp() {
        val start = dayStart()
        val plan = QiyamReminder.nightPlan(start, ishaMinutes = 19 * 60 + 12, fajrNextMinutes = 5 * 60 + 14)
        composeTestRule.setContent {
            MyApplicationTheme {
                QiyamScreen(onBack = {}, previewPlan = plan, previewExactAllowed = true, )
            }
        }
        composeTestRule.onNodeWithTag("qiyam_switch").assertExists()
        composeTestRule.onNodeWithTag("qiyam_plan").assertExists()
        composeTestRule.onRoot().captureRoboImage("build/visual/qiyam-360dp.png")
    }

    @Test
    fun qiyam_screen_with_the_switch_on_360dp() {
        val start = dayStart()
        val plan = QiyamReminder.nightPlan(start, ishaMinutes = 19 * 60 + 12, fajrNextMinutes = 5 * 60 + 14)
        QiyamPrefs.setOn(RuntimeEnvironment.getApplication(), true)
        composeTestRule.setContent {
            MyApplicationTheme {
                QiyamScreen(onBack = {}, previewPlan = plan, previewExactAllowed = true)
            }
        }
        composeTestRule.onNodeWithTag("qiyam_switch").assertExists()
        composeTestRule.onRoot().captureRoboImage("build/visual/qiyam-on-360dp.png")
    }

    @Test
    fun qiyam_screen_shows_the_exact_alarm_warning_when_denied() {
        val start = dayStart()
        val plan = QiyamReminder.nightPlan(start, ishaMinutes = 19 * 60 + 12, fajrNextMinutes = 5 * 60 + 14)
        composeTestRule.setContent {
            MyApplicationTheme {
                QiyamScreen(onBack = {}, previewPlan = plan, previewExactAllowed = false)
            }
        }
        composeTestRule.onNodeWithTag("qiyam_exact_warning").assertExists()
        composeTestRule.onRoot().captureRoboImage("build/visual/qiyam-exact-denied-360dp.png")
    }

    @Test
    fun qada_screen_shot_360dp() {
        val ctx = RuntimeEnvironment.getApplication()
        QadaStore.setCount(ctx, QadaStore.FASTING, 7)
        QadaStore.setCount(ctx, "fajr", 12)
        QadaStore.setCount(ctx, "dhuhr", 3)
        QadaStore.setCount(ctx, "asr", 0)
        QadaStore.markDone(ctx, "maghrib")
        QadaStore.setCount(ctx, "isha", 2)
        composeTestRule.setContent {
            MyApplicationTheme { QadaScreen(onBack = {}) }
        }
        composeTestRule.onNodeWithTag("qada_row_fasting").assertExists()
        composeTestRule.onNodeWithTag("qada_row_isha").assertExists()
        composeTestRule.onRoot().captureRoboImage("build/visual/qada-360dp.png")
    }
}
