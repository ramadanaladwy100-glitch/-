package com.example

import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.quran.QuranSurahTextProvider
import com.example.data.theme.WallpaperScreen
import com.example.data.theme.WallpaperStore
import com.example.ui.components.WallpaperBox
import com.example.ui.screens.AzkarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.WallpaperSettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TarteeliViewModel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** لقطات قسم الخلفيات: شاشة الإعدادات + شاشات بخلفياتها في الوضعين. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], qualifiers = RobolectricDeviceQualifiers.Pixel8)
class WallpaperShotsTest {
    @get:Rule val compose = createComposeRule()
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Before fun setUp() {
        QuranSurahTextProvider.init(app)
        System.setProperty("roborazzi.test.record", "true")
        File("build/visual").mkdirs()
    }

    private fun shot(name: String) {
        compose.onRoot().captureRoboImage(filePath = "build/visual/$name.png")
    }

    @Test fun settings_section_shows_the_choices_and_preview() {
        WallpaperStore.setSelected(app, WallpaperScreen.HOME, "madinah")
        WallpaperStore.setSelected(app, WallpaperScreen.PRAYER, "lanterns")
        WallpaperStore.setSelected(app, WallpaperScreen.QIBLA, "kaaba")
        compose.setContent {
            MyApplicationTheme(darkTheme = false) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { WallpaperSettingsScreen(onClose = {}) }
                }
            }
        }
        shot("wallpaper-settings")
    }

    @Test fun home_screen_with_madinah_wallpaper() {
        WallpaperStore.setSelected(app, WallpaperScreen.HOME, "madinah")
        val vm = TarteeliViewModel(app)
        compose.setContent {
            MyApplicationTheme(darkTheme = false) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface {
                        WallpaperBox(WallpaperScreen.HOME) {
                            HomeScreen(viewModel = vm, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
        shot("wallpaper-home-madinah")
    }

    @Test fun azkar_screen_with_wallpaper_in_dark_mode() {
        WallpaperStore.setSelected(app, WallpaperScreen.AZKAR, "lanterns")
        val vm = TarteeliViewModel(app)
        compose.setContent {
            MyApplicationTheme(darkTheme = true) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface {
                        WallpaperBox(WallpaperScreen.AZKAR) {
                            AzkarScreen(viewModel = vm, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
        shot("wallpaper-azkar-dark")
    }
}
