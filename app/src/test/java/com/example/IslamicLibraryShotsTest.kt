package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.example.data.islamiclib.IslamicLibrary
import com.example.ui.screens.IslamicBookReader
import com.example.ui.screens.IslamicLibraryScreen
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** لقطات المكتبة الإسلامية: شاشة المكتبة والقارئ. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi", application = AlarmTestApp::class)
class IslamicLibraryShotsTest {

    @get:Rule val compose = createComposeRule()
    private val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun library_grid() {
        compose.setContent { MyApplicationTheme { IslamicLibraryScreen(onBack = {}) } }
        compose.onNodeWithTag("islamic_library", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("lib_grid", useUnmergedTree = true).assertExists()
        compose.onRoot().captureRoboImage(filePath = "build/visual/lib-grid.png")
    }

    @Test
    fun reader_page() {
        val book = IslamicLibrary.load(ctx).first { it.slug == "nawawi40" }
        compose.setContent { MyApplicationTheme { IslamicBookReader(book = book, onBack = {}) } }
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithTag("reader_text").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("reader_body", useUnmergedTree = true).assertExists()
        compose.onRoot().captureRoboImage(filePath = "build/visual/lib-reader.png")
    }
}
