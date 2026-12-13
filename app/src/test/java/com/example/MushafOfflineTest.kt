package com.example

import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.mushaf.MushafPdfManager
import com.example.ui.components.MushafPdfViewer
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** المصحف أوفلاين: الصفحات بتيجي من الملف اللي على الجهاز، والزرار بيظهر لو الملف مش موجود. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28])
class MushafOfflineTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun show(manager: MushafPdfManager) {
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { MushafPdfViewer(manager, modifier = Modifier.fillMaxSize()) }
                }
            }
        }
    }

    @Test
    fun without_download_the_bulk_download_button_is_visible() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        com.example.data.quran.QuranSurahTextProvider.init(app)
        val manager = MushafPdfManager(app)
        assertFalse(manager.isReady())
        assertNull(manager.renderPage(1, 800))
        show(manager)
        composeTestRule.onNodeWithTag("mushaf_prompt_download").assertExists()
    }

    @Test
    fun layout_choice_is_saved_and_restored() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        com.example.data.more.MushafLayoutPrefs.set(app, com.example.data.more.MushafLayoutPrefs.IMMERSIVE)
        org.junit.Assert.assertEquals(com.example.data.more.MushafLayoutPrefs.IMMERSIVE, com.example.data.more.MushafLayoutPrefs.layout.value)
        com.example.data.more.MushafLayoutPrefs.load(app)
        org.junit.Assert.assertEquals(com.example.data.more.MushafLayoutPrefs.IMMERSIVE, com.example.data.more.MushafLayoutPrefs.layout.value)
        com.example.data.more.MushafLayoutPrefs.set(app, com.example.data.more.MushafLayoutPrefs.CLASSIC)
        org.junit.Assert.assertEquals(com.example.data.more.MushafLayoutPrefs.CLASSIC, com.example.data.more.MushafLayoutPrefs.layout.value)
    }

    @Test
    fun tafsir_sits_in_the_bottom_toolbar() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        com.example.data.quran.QuranSurahTextProvider.init(app)
        val manager = MushafPdfManager(app)
        var opened = 0
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { MushafPdfViewer(manager, modifier = Modifier.fillMaxSize(), onOpenTafsir = { opened++ }) }
                }
            }
        }
        composeTestRule.onNodeWithTag("mushaf_menu_التفسير").assertExists().performClick()
        composeTestRule.runOnIdle { org.junit.Assert.assertEquals(1, opened) }
    }

    @Test
    fun downloaded_file_hides_the_button_and_is_the_page_source() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        com.example.data.quran.QuranSurahTextProvider.init(app)
        // ملف كبير على الجهاز: القارئ لازم يحاول يقرا منه بدل النت، والفشل بيرجع null مش استثناء
        File(app.filesDir, "mushaf_hafs.pdf").writeBytes(ByteArray(1_100_000))
        val manager = MushafPdfManager(app)
        assertTrue(manager.isReady())
        assertNull(manager.renderPage(1, 800))
        show(manager)
        composeTestRule.onNodeWithTag("mushaf_prompt_download").assertDoesNotExist()
    }
}
