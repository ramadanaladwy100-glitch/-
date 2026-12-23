package com.example

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import com.example.ui.screens.DuasLibraryScreen
import com.example.ui.screens.FiqhScreen
import com.example.ui.screens.HajjScreen
import com.example.ui.screens.QisasScreen
import com.example.ui.screens.SalawatScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.THEME_CREAM
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * لقطات الشاشات اللي اتظبطت في التصميم الفاتح الجديد (بدون ViewModel):
 * الفقه، الحج، القصص، الأدعية، الصلاة على النبي.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxxhdpi", sdk = [36])
class CreamScreensShotsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setup() {
        System.setProperty("roborazzi.test.record", "true")
        File("build/visual").mkdirs()
    }

    @Test
    fun cream_fiqh() {
        composeTestRule.setContent {
            MyApplicationTheme(themeId = THEME_CREAM, darkTheme = false) {
                FiqhScreen(onBack = {}, modifier = Modifier.fillMaxSize())
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/cream-fiqh.png")
    }

    @Test
    fun cream_hajj() {
        composeTestRule.setContent {
            MyApplicationTheme(themeId = THEME_CREAM, darkTheme = false) {
                HajjScreen(onBack = {}, modifier = Modifier.fillMaxSize())
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/cream-hajj.png")
    }

    @Test
    fun cream_qisas() {
        composeTestRule.setContent {
            MyApplicationTheme(themeId = THEME_CREAM, darkTheme = false) {
                QisasScreen(onBack = {})
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/cream-qisas.png")
    }

    @Test
    fun cream_duas() {
        composeTestRule.setContent {
            MyApplicationTheme(themeId = THEME_CREAM, darkTheme = false) {
                DuasLibraryScreen(onBack = {})
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/cream-duas.png")
    }

    @Test
    fun cream_salawat() {
        composeTestRule.setContent {
            MyApplicationTheme(themeId = THEME_CREAM, darkTheme = false) {
                SalawatScreen(onBack = {})
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/cream-salawat.png")
    }
}
