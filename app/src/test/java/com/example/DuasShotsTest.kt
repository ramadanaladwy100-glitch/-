package com.example

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.example.ui.screens.DuasLibraryScreen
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
class DuasShotsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun duas_library_shots() {
        composeTestRule.setContent { MyApplicationTheme { DuasLibraryScreen(onBack = {}, modifier = Modifier.fillMaxSize()) } }
        composeTestRule.onNodeWithTag("duas_screen").assertExists()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/duas-all.png")
        composeTestRule.onNodeWithTag("duas_cat_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/duas-sabah.png")
    }
}
