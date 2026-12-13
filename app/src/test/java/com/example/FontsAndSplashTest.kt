package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.more.FontPrefs
import com.example.ui.components.BrandSplash
import com.example.ui.screens.FontsScreen
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], qualifiers = "w360dp-h1400dp")
class FontsAndSplashTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun fonts_screen_lists_fonts_and_saves_the_choice() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        FontPrefs.load(app)
        composeTestRule.setContent { MyApplicationTheme { FontsScreen(onBack = {}) } }
        composeTestRule.onNodeWithTag("fonts_app_header").assertExists()
        composeTestRule.onNodeWithTag("font_app_amiri").performScrollTo().performClick()
        composeTestRule.runOnIdle { assertEquals("amiri", FontPrefs.appFont.value) }
        composeTestRule.onNodeWithTag("font_quran_scheherazade").performScrollTo().performClick()
        composeTestRule.runOnIdle { assertEquals("scheherazade", FontPrefs.quranFont.value) }
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/fonts-screen.png")
        // نرجّع الافتراضي عشان باقي اللقطات متتأثرش
        FontPrefs.setApp(app, "system")
        FontPrefs.setQuran(app, "system")
    }

    @Test
    fun splash_animation_frames() {
        composeTestRule.setContent {
            MyApplicationTheme {
                Row(Modifier.fillMaxSize()) {
                    listOf(0.10f, 0.40f, 0.65f, 0.95f).forEach { t ->
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            BrandSplash(progressOverride = t)
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/splash-frames.png")
    }
}
