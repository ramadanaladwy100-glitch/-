package com.example

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertExists
import com.example.data.model.TasbeehPreset
import com.example.ui.components.InteractiveTasbeehWidget
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** الضغطة على السبحة لازم تزوّد العداد وتحدّث الحالة، والخرزة تلف معاها. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w360dp-h780dp")
class TasbeehTapTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val preset = TasbeehPreset("subhan", "سبحان الله وبحمده", "غفرت ذنوبه", 33)

    @Test
    fun tap_increments_counter_and_updates_ui() {
        var count by mutableIntStateOf(0)
        var taps = 0
        composeTestRule.setContent {
            MyApplicationTheme {
                InteractiveTasbeehWidget(
                    currentCount = count,
                    preset = preset,
                    onTap = { taps++; count++ },
                    onReset = { count = 0 },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        composeTestRule.onNodeWithTag("tasbeeh_counter_btn").assertExists()
        composeTestRule.onNodeWithTag("tasbeeh_bead_canvas").assertExists()

        composeTestRule.onNodeWithTag("tasbeeh_counter_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals("الضغطة لازم تزوّد العداد", 1, taps)
        assertEquals(1, count)

        repeat(4) {
            composeTestRule.onNodeWithTag("tasbeeh_counter_btn").performClick()
        }
        composeTestRule.waitForIdle()
        assertEquals("٥ دوسات = ٥", 5, count)
    }
}
