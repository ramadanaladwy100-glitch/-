package com.example

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import com.example.ui.screens.ShareRewardScreen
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
class RewardShotsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun share_reward_screen_shot() {
        composeTestRule.setContent { MyApplicationTheme { ShareRewardScreen(onBack = {}, modifier = Modifier.fillMaxSize()) } }
        composeTestRule.onNodeWithTag("share_reward_screen").assertExists()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/share-reward.png")
    }
}
