package com.example

import android.app.Application
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import org.junit.Assert.assertEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.AudioScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TarteeliViewModel
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** لقطتين لسه محتاجينهم: قسم القراء بشكلُه الجديد، والمصحف وشارة «تلقائي» في شريط تحت. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxxhdpi", sdk = [36])
class RoundFiveExtraShotsTest {
    @get:Rule val composeTestRule = createComposeRule()

    @org.junit.Before fun setup() {
        System.setProperty("roborazzi.test.record", "true")
        java.io.File("build/visual").mkdirs()
    }

    private fun app(): Application = ApplicationProvider.getApplicationContext()

    @Test
    fun the_reciters_section_is_one_simple_list() {
        val vm = TarteeliViewModel(app())
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { AudioScreen(viewModel = vm, onBack = {}) }
                }
            }
        }
        composeTestRule.waitForIdle()
        Thread.sleep(1500)
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/reciters-360dp.png")
    }

    @Test
    fun the_mushaf_bottom_bar_shows_the_auto_badge() {
        val a = app()
        com.example.data.quran.QuranSurahTextProvider.init(a)
        try {
            java.io.File(a.filesDir, "madinah_svg").mkdirs()
            java.io.File("/tmp/madinah/050.svg").copyTo(java.io.File(a.filesDir, "madinah_svg/050.svg"), overwrite = true)
        } catch (_: Throwable) {}
        a.getSharedPreferences("tarteeli_mushaf", android.content.Context.MODE_PRIVATE).edit().putInt("last_page", 50).apply()
        val vm = TarteeliViewModel(a)
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { QuranScreen(vm) }
                }
            }
        }
        composeTestRule.waitForIdle()
        Thread.sleep(3000)
        // نشيل أي نافذة «نزّل المصحف كامل؟» عشان الشريط اللي تحت يبان
        for (label in listOf("بعدين", "بعدًا", "لاحقًا", "إغلاق")) {
            try {
                composeTestRule.onAllNodesWithText(label).onFirst().performClick()
                composeTestRule.waitForIdle()
                Thread.sleep(800)
                break
            } catch (_: Throwable) {
            }
        }
        Thread.sleep(1200)
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/mushaf-auto-360dp.png")
    }

    /**
     * شارة «تلقائي» بتظهر في الشريط وقت ما الصفحة بتتقرأ، وبتختفي لما الوقف.
     * بنضغط نفس الزرار اللي المستخدم بيضغطه (استمع للصفحة) بدل أي حالة مصطنعة.
     */
    @Test
    fun the_auto_badge_shows_while_reading_and_hides_when_stopped() {
        val a = app()
        com.example.data.quran.QuranSurahTextProvider.init(a)
        try {
            java.io.File(a.filesDir, "madinah_svg").mkdirs()
            java.io.File("/tmp/madinah/050.svg").copyTo(java.io.File(a.filesDir, "madinah_svg/050.svg"), overwrite = true)
        } catch (_: Throwable) {}
        a.getSharedPreferences("tarteeli_mushaf", android.content.Context.MODE_PRIVATE).edit().putInt("last_page", 50).apply()
        val vm = TarteeliViewModel(a)
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { QuranScreen(vm) }
                }
            }
        }
        composeTestRule.waitForIdle()
        Thread.sleep(3000)
        for (label in listOf("بعدين", "بعدًا", "لاحقًا", "إغلاق")) {
            try {
                composeTestRule.onAllNodesWithText(label).onFirst().performClick()
                composeTestRule.waitForIdle()
                Thread.sleep(800)
                break
            } catch (_: Throwable) {
            }
        }
        composeTestRule.waitForIdle()

        // نروح للمصحف النصي (الشارة عايشة هناك، مش في وضع الصفحات المصوّرة)
        composeTestRule.onAllNodesWithTag("mushaf_menu_المزيد").onFirst().performClick()
        composeTestRule.waitForIdle()
        Thread.sleep(800)
        composeTestRule.onAllNodesWithTag("mushaf_text_mode_btn").onFirst().performClick()
        composeTestRule.waitForIdle()
        Thread.sleep(1500)

        // ١) الشاشة واقفة: مفيش شارة
        assertEquals(
            "الشارة ظاهرة والصفحة واقفة",
            0,
            composeTestRule.onAllNodesWithTag("auto_next_toggle").fetchSemanticsNodes().size
        )

        // ٢) نضغط «استمع للصفحة» زي المستخدم بالظبط
        composeTestRule.onAllNodesWithTag("quran_listen_fab").onFirst().performClick()
        composeTestRule.waitForIdle()
        Thread.sleep(1500)
        composeTestRule.waitForIdle()
        assertEquals(
            "الشارة مش ظاهرة والصفحة بتتقرأ",
            1,
            composeTestRule.onAllNodesWithTag("auto_next_toggle").fetchSemanticsNodes().size
        )
        assertEquals(
            "نص الشارة غلط",
            1,
            composeTestRule.onAllNodesWithText("تلقائي").fetchSemanticsNodes().size
        )
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/mushaf-auto-reading-360dp.png")

        // ٣) نوقف: الشارة تختفي
        composeTestRule.onAllNodesWithTag("quran_listen_fab").onFirst().performClick()
        composeTestRule.waitForIdle()
        Thread.sleep(1000)
        composeTestRule.waitForIdle()
        assertEquals(
            "الشارة فضلت ظاهرة بعد الوقف",
            0,
            composeTestRule.onAllNodesWithTag("auto_next_toggle").fetchSemanticsNodes().size
        )
    }

    /**
     * شارة «تلقائي» في المصحف المصوَّر (اللي بيفتح افتراضيًا): بتظهر وقت التشغيل،
     * والدوس عليها يقفلها ويفضل محفوظ بعد إغلاق الشاشة.
     */
    @Test
    fun the_auto_toggle_in_the_image_mushaf_shows_and_stays_off() {
        val a = app()
        com.example.data.quran.QuranSurahTextProvider.init(a)
        try {
            java.io.File(a.filesDir, "madinah_svg").mkdirs()
            java.io.File("/tmp/madinah/050.svg").copyTo(java.io.File(a.filesDir, "madinah_svg/050.svg"), overwrite = true)
        } catch (_: Throwable) {}
        a.getSharedPreferences("tarteeli_mushaf", android.content.Context.MODE_PRIVATE).edit().putInt("last_page", 50).apply()
        com.example.data.more.AutoNextPrefs.setOn(a, true)
        val vm = TarteeliViewModel(a)
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { QuranScreen(vm) }
                }
            }
        }
        composeTestRule.waitForIdle()
        Thread.sleep(3000)
        for (label in listOf("بعدين", "بعدًا", "لاحقًا", "إغلاق")) {
            try {
                composeTestRule.onAllNodesWithText(label).onFirst().performClick()
                composeTestRule.waitForIdle()
                Thread.sleep(600)
                break
            } catch (_: Throwable) {
            }
        }
        composeTestRule.waitForIdle()

        // وقف: مفيش شارة في المصحف المصوَّر
        assertEquals(
            "الشارة ظاهرة والمصحف واقف",
            0,
            composeTestRule.onAllNodesWithTag("mushaf_auto_next_toggle").fetchSemanticsNodes().size
        )

        // نشغّل الصفحة
        composeTestRule.onAllNodesWithTag("mushaf_listen_btn").onFirst().performClick()
        composeTestRule.waitForIdle()
        Thread.sleep(1500)
        composeTestRule.waitForIdle()
        assertEquals(
            "الشارة مش ظاهرة والمصحف بيتقرأ",
            1,
            composeTestRule.onAllNodesWithTag("mushaf_auto_next_toggle").fetchSemanticsNodes().size
        )
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/mushaf-image-auto-360dp.png")

        // ندوس عليها: تتقفل وتتحفظ
        composeTestRule.onAllNodesWithTag("mushaf_auto_next_toggle").onFirst().performClick()
        composeTestRule.waitForIdle()
        Thread.sleep(500)
        assertEquals("الحفظ مش اتغيّر", false, com.example.data.more.AutoNextPrefs.on(a))
        assertEquals(
            "نص الشارة بعد القفل غلط",
            1,
            composeTestRule.onAllNodesWithText("تلقائي مقفول").fetchSemanticsNodes().size
        )

        // نرجّعها زي ما كانت
        composeTestRule.onAllNodesWithTag("mushaf_auto_next_toggle").onFirst().performClick()
        composeTestRule.waitForIdle()
        Thread.sleep(300)
        assertEquals("الشارة مش رجعت مفتوحة", true, com.example.data.more.AutoNextPrefs.on(a))
    }
}
