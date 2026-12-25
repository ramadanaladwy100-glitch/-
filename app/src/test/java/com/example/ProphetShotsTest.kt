package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.data.qisas.ProphetStories
import com.example.ui.screens.ProphetStoriesScreen
import com.example.ui.screens.ProphetStoryReader
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** لقطات «قصص الأنبياء»: الفهرس، قارئ قصة فيها آيات وأحاديث، وقصة مادتها قليلة. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi", application = AlarmTestApp::class)
class ProphetShotsTest {

    @get:Rule val compose = createComposeRule()
    private val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun prophet_index() {
        compose.setContent { MyApplicationTheme { ProphetStoriesScreen(onBack = {}) } }
        compose.waitUntil(timeoutMillis = 20_000) {
            compose.onAllNodesWithTag("prophet_card_adam").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("prophet_header", useUnmergedTree = true).assertExists()
        compose.onRoot().captureRoboImage(filePath = "build/visual/prophets-index.png")
    }

    @Test
    fun prophet_reader_verses() {
        ProphetStories.clearCache()
        val musa = ProphetStories.byId(ctx, "musa")!!
        compose.setContent { MyApplicationTheme { ProphetStoryReader(story = musa, onBack = {}) } }
        compose.waitUntil(timeoutMillis = 20_000) {
            compose.onAllNodesWithTag("reader_body").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onRoot().captureRoboImage(filePath = "build/visual/prophets-reader-intro.png")

        // نتنقّل لفصل فيه آيات وأحاديث
        compose.onNodeWithTag("reader_next").performClick()
        compose.onNodeWithTag("reader_next").performClick()
        compose.onRoot().captureRoboImage(filePath = "build/visual/prophets-reader-chapter.png")

        // آخر الصفحة: لازم آخر إطار يبان كامل فوق شريط التحكم
        repeat(4) { compose.onNodeWithTag("reader_body").performTouchInput { swipeUp() } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(filePath = "build/visual/prophets-reader-bottom.png")
    }

    @Test
    fun prophet_reader_limited_material() {
        ProphetStories.clearCache()
        val dhulkifl = ProphetStories.byId(ctx, "dhulkifl")!!
        compose.setContent { MyApplicationTheme { ProphetStoryReader(story = dhulkifl, onBack = {}) } }
        compose.waitUntil(timeoutMillis = 20_000) {
            compose.onAllNodesWithTag("reader_body").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onRoot().captureRoboImage(filePath = "build/visual/prophets-limited.png")
    }

    @Test
    fun library_with_header() {
        compose.setContent { MyApplicationTheme { com.example.ui.screens.IslamicLibraryScreen(onBack = {}) } }
        compose.onNodeWithTag("lib_header", useUnmergedTree = true).assertExists()
        compose.onRoot().captureRoboImage(filePath = "build/visual/lib-header.png")
    }
}
