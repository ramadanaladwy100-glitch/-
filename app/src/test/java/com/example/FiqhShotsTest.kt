package com.example

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.example.ui.screens.FiqhScreen
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], qualifiers = "w360dp-h780dp")
class FiqhShotsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun fiqh_chapters_and_matn() {
        composeTestRule.setContent { MyApplicationTheme { FiqhScreen(onBack = {}, modifier = Modifier.fillMaxSize()) } }
        composeTestRule.onNodeWithTag("fiqh_screen").assertExists()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/fiqh-chapters.png")
        composeTestRule.onNodeWithTag("fiqh_chapter_wudu").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fiqh_chapter_detail").assertExists()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/fiqh-wudu.png")
    }
}
