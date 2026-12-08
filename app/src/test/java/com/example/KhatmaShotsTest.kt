package com.example

import android.app.Application
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.WirdScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TarteeliViewModel
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** لقطات شاشة الختمة الجديدة للتحقق البصري (بداية، ورد بكره، نهاية الختمة). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxxhdpi", sdk = [36])
class KhatmaShotsTest {
    @get:Rule val composeTestRule = createComposeRule()

    @org.junit.Before fun setup() {
        System.setProperty("roborazzi.test.record", "true")
        java.io.File("build/visual").mkdirs()
    }

    private fun app(): Application = ApplicationProvider.getApplicationContext()

    private fun newKhatma(days: Int): Long = runBlocking {
        com.example.data.local.TarteeliDatabase.getDatabase(app()).tarteeliDao()
            .insertKhatma(com.example.data.local.KhatmaEntity(title = "ختمة 1", totalPages = 604, targetDays = days))
    }

    private fun render() {
        val a = app()
        val vm = TarteeliViewModel(a)
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { WirdScreen(vm) {} }
                }
            }
        }
    }

    private fun shoot(name: String) {
        composeTestRule.waitForIdle()
        Thread.sleep(1200)
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/$name")
    }

    @Test fun khatma_start() {
        val a = app()
        com.example.data.quran.QuranSurahTextProvider.init(a)
        // شاشة البداية لازم تكون من غير أي ختمة محفوظة
        runBlocking {
            val dao = com.example.data.local.TarteeliDatabase.getDatabase(a).tarteeliDao()
            dao.getAllKhatmat().first().forEach { dao.deleteKhatma(it) }
        }
        render()
        shoot("khatma-start.png")
    }

    @Test fun khatma_next_day() {
        val a = app()
        com.example.data.quran.QuranSurahTextProvider.init(a)
        val id = newKhatma(30)
        com.example.data.more.MoreStore.setKhatmaDoneDays(a, id, setOf(0))
        render()
        shoot("khatma-next.png")
    }

    @Test fun khatma_finished() {
        val a = app()
        com.example.data.quran.QuranSurahTextProvider.init(a)
        val id = newKhatma(30)
        com.example.data.more.MoreStore.setKhatmaDoneDays(a, id, (0 until 30).toSet())
        render()
        shoot("khatma-done.png")
    }

    @Test fun tasbih_shape() {
        val preset = com.example.data.model.TasbeehPreset(
            id = "subhan",
            text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            virtue = "",
            defaultTarget = 33
        )
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface {
                        com.example.ui.components.InteractiveTasbeehWidget(
                            currentCount = 47,
                            preset = preset,
                            onTap = {},
                            onReset = {}
                        )
                    }
                }
            }
        }
        shoot("tasbih-shape.png")
    }
}
