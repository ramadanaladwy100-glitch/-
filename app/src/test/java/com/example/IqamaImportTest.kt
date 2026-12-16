package com.example

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.notifications.IqamaAudio
import com.example.data.notifications.NotificationPrefs
import com.example.data.quran.QuranSurahTextProvider
import com.example.ui.screens.AdhanScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TarteeliViewModel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], qualifiers = RobolectricDeviceQualifiers.Pixel8)
class IqamaImportTest {
    @get:Rule val compose = createComposeRule()
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Test fun import_keeps_the_exact_bytes_and_never_overwrites_existing_recordings() {
        assertTrue(BuildConfig.ASSISTANT_ENABLED)
        assertTrue(IqamaAudio.available(app))
        val first = ByteArray(1500) { 21 }
        val second = ByteArray(1500) { 42 }
        val keep = IqamaAudio.importRecording(app, first.inputStream())
        val selected = IqamaAudio.importRecording(app, second.inputStream())
        assertNotEquals(keep, selected)
        assertArrayEquals(first, keep.readBytes())
        assertArrayEquals(second, selected.readBytes())
        assertEquals(selected, IqamaAudio.selected(app)?.file)
        assertEquals(0, IqamaAudio.selected(app)?.rawId)
        assertThrows(IllegalStateException::class.java) { IqamaAudio.importRecording(app, ByteArray(0).inputStream()) }
        assertEquals(selected.absolutePath, NotificationPrefs.iqamaCustomPath(app))
    }

    @Test fun personal_adhan_shows_offline_import_controls() {
        QuranSurahTextProvider.init(app)
        IqamaAudio.importRecording(app, ByteArray(1500) { 42 }.inputStream())
        val vm = TarteeliViewModel(app)
        compose.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { Box(Modifier.fillMaxSize()) { AdhanScreen(vm) } }
                }
            }
        }
        compose.onNodeWithTag("adhan_content").performScrollToNode(hasTestTag("iqama_card"))
        compose.onNodeWithTag("adhan_content").performScrollToNode(hasTestTag("iqama_pick_btn"))
        compose.onNodeWithTag("iqama_source_label").assertExists()
        compose.onNodeWithTag("iqama_pick_btn").assertExists()
        System.setProperty("roborazzi.test.record", "true")
        File("build/visual").mkdirs()
        compose.onRoot().captureRoboImage(filePath = "build/visual/iqama-personal-import.png")
    }
}
