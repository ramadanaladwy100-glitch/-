package com.example

import android.app.Application
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.TasbeehPreset
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** لقطات نسخ السبحة القديمة بثيم البنفسجي (theme_idx = 3) عشان المستخدم يختار. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxxhdpi", sdk = [36])
class TasbihCompareShotsTest {
    @get:Rule val composeTestRule = createComposeRule()
    private val preset = TasbeehPreset(
        id = "subhan",
        text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
        virtue = "",
        defaultTarget = 33
    )

    @org.junit.Before fun setup() {
        System.setProperty("roborazzi.test.record", "true")
        java.io.File("build/visual").mkdirs()
        ApplicationProvider.getApplicationContext<Application>()
            .getSharedPreferences("tarteeli_tasbeeh", android.content.Context.MODE_PRIVATE)
            .edit().putInt("theme_idx", 3).apply()
    }

    private fun shoot(name: String) {
        composeTestRule.waitForIdle()
        Thread.sleep(900)
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/$name")
    }

    @Test fun tasbih_6fb11c0_purple() {
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface {
                        com.example.legacy.a.Tasbih6fb11c0(
                            currentCount = 47, preset = preset, onTap = {}, onReset = {}
                        )
                    }
                }
            }
        }
        shoot("tasbih-6fb11c0-purple.png")
    }

    @Test fun tasbih_c3eac89_purple() {
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface {
                        com.example.legacy.b.TasbihC3eac89(
                            currentCount = 47, preset = preset, onTap = {}, onReset = {}
                        )
                    }
                }
            }
        }
        shoot("tasbih-c3eac89-purple.png")
    }

    @Test fun tasbih_3df9733_default() {
        ApplicationProvider.getApplicationContext<Application>()
            .getSharedPreferences("tarteeli_tasbeeh", android.content.Context.MODE_PRIVATE)
            .edit().putInt("theme_idx", 0).apply()
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface {
                        com.example.legacy.c.Tasbih3df9733(
                            currentCount = 47, preset = preset, onTap = {}, onReset = {}
                        )
                    }
                }
            }
        }
        shoot("tasbih-3df9733-default.png")
    }

    @Test fun tasbih_9b0d028_default() {
        ApplicationProvider.getApplicationContext<Application>()
            .getSharedPreferences("tarteeli_tasbeeh", android.content.Context.MODE_PRIVATE)
            .edit().putInt("theme_idx", 0).apply()
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface {
                        com.example.legacy.d.Tasbih9b0d028(
                            currentCount = 47, preset = preset, onTap = {}, onReset = {}
                        )
                    }
                }
            }
        }
        shoot("tasbih-9b0d028-default.png")
    }
}
