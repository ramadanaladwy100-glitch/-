package com.example

import android.app.Application
import android.media.MediaPlayer
import android.os.Looper
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.mushaf.MushafPdfManager
import com.example.data.quran.QuranSurahTextProvider
import com.example.ui.components.MushafPdfViewer
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import java.io.RandomAccessFile
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.util.DataSource

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = RobolectricDeviceQualifiers.Pixel8)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OfflineMushafPlaybackTest {
    @get:Rule val compose = createComposeRule()

    @Test fun picker_uses_download_and_does_not_start_until_seek_completes() {
        val app: Application = ApplicationProvider.getApplicationContext()
        QuranSurahTextProvider.init(app)
        val dir = File(app.filesDir, "madinah_svg").apply { mkdirs() }
        (1..4).forEach { page ->
            val name = "%03d.svg".format(java.util.Locale.ROOT, page)
            val source = File("/tmp/madinah/$name")
            if (source.exists()) source.copyTo(File(dir, name), overwrite = true)
        }
        app.getSharedPreferences("tarteeli_mushaf", 0).edit()
            .putInt("last_page", 1).putBoolean("download_prompt_seen", true).apply()
        val recording = File(app.filesDir, "surah_audio/afasy/001.mp3")
        recording.parentFile?.mkdirs()
        // ShadowMediaPlayer provides the decoded MP3 duration; no network or duplicate audio.
        RandomAccessFile(recording, "rw").use { it.setLength(837734) }
        val source = DataSource.toDataSource(recording.absolutePath)
        ShadowMediaPlayer.addMediaInfo(source, ShadowMediaPlayer.MediaInfo(51931, 0))
        var player: MediaPlayer? = null
        ShadowMediaPlayer.setCreateListener { m, shadow -> player = m; shadow.seekDelay = -1 }
        try {
            compose.setContent {
                MyApplicationTheme {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Surface {
                            MushafPdfViewer(MushafPdfManager(app), initialAyahReciter = "Alafasy_128kbps",
                                localSurahPath = { folder, surah -> recording.absolutePath.takeIf { folder == "Alafasy_128kbps" && surah == 1 } })
                        }
                    }
                }
            }
            Thread.sleep(1200)
            compose.onNodeWithTag("mushaf_pick_ayah_btn").performClick()
            compose.onNodeWithTag("mushaf_ayah_1_2").performClick()
            shadowOf(Looper.getMainLooper()).idle()
            compose.runOnIdle {
                val m = requireNotNull(player)
                val shadow = shadowOf(m)
                assertEquals(source, shadow.dataSource)
                assertFalse(m.isPlaying)
                assertEquals(12268, shadow.pendingSeek)
                shadow.invokeSeekCompleteListener()
                assertTrue(m.isPlaying)
                assertTrue(m.currentPosition in 12268..12360)
            }
            compose.onNodeWithTag("mushaf_local_audio_status").assertTextEquals("تشغيل من الآية 2 بدون نت")
            System.setProperty("roborazzi.test.record", "true")
            File("build/visual").mkdirs()
            compose.onRoot().captureRoboImage(filePath = "build/visual/mushaf-offline-ayah.png")
        } finally {
            ShadowMediaPlayer.setCreateListener(null)
        }
    }
}
