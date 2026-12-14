package com.example

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.example.ui.screens.HajjScreen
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
class HajjShotsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun hajj_steps_and_checklist() {
        composeTestRule.setContent { MyApplicationTheme { HajjScreen(onBack = {}, modifier = Modifier.fillMaxSize()) } }
        composeTestRule.onNodeWithTag("hajj_screen").assertExists()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/hajj-umrah.png")
        composeTestRule.onNodeWithTag("hajj_done_umrah_ihram").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/hajj-umrah-done.png")
        composeTestRule.onNodeWithTag("hajj_track_hajj").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/hajj-hajj.png")
    }
}
