package com.example

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.ui.screens.QisasScreen
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** لقطات قسم «قصص الأنبياء والصحابة»: فهرس الـ٢٥ نبي، قارئ قصة، وسير الصحابة. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], qualifiers = "w360dp-h780dp")
class QisasShotsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun qisas_list_and_detail() {
        composeTestRule.setContent {
            MyApplicationTheme { QisasScreen(onBack = {}, modifier = Modifier.fillMaxSize()) }
        }
        composeTestRule.onNodeWithTag("qisas_screen").assertExists()
        composeTestRule.waitUntil(timeoutMillis = 20_000) {
            composeTestRule.onAllNodesWithTag("prophet_card_adam").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/qisas-list.png")

        composeTestRule.onNodeWithTag("qisas_prophet_list")
            .performScrollToNode(hasTestTag("prophet_card_yusuf"))
        composeTestRule.onNodeWithTag("prophet_card_yusuf").performClick()
        composeTestRule.waitUntil(timeoutMillis = 20_000) {
            composeTestRule.onAllNodesWithTag("reader_body").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/qisas-detail.png")
    }

    @Test
    fun sahaba_list_and_detail() {
        composeTestRule.setContent {
            MyApplicationTheme { QisasScreen(onBack = {}, modifier = Modifier.fillMaxSize()) }
        }
        composeTestRule.onNodeWithTag("qisas_filter_sahaba").performClick()
        composeTestRule.waitUntil(timeoutMillis = 20_000) {
            composeTestRule.onAllNodesWithTag("qissa_card_abubakr").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("qissa_card_abubakr").performClick()
        composeTestRule.onNodeWithTag("qissa_detail").assertExists()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/qisas-sahaba.png")
    }
}
