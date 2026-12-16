package com.example

import android.app.Application
import android.media.MediaPlayer
import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.Surface
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.audio.AyahSegment
import com.example.data.audio.AyahSegmentPlayer
import com.example.data.audio.OfflineAyahTimings
import com.example.data.quran.QuranSurahTextProvider
import com.example.ui.screens.HifzScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TarteeliViewModel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import java.util.concurrent.TimeUnit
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
class HifzPlaybackTest {
    @get:Rule val compose = createComposeRule()
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Test fun timed_repeat_does_not_count_or_seek_before_selected_ayah_ends() {
        val src = DataSource.toDataSource("/offline/001.mp3")
        ShadowMediaPlayer.addMediaInfo(src, ShadowMediaPlayer.MediaInfo(51931, 0))
        var media: MediaPlayer? = null
        val counts = mutableListOf<Int>()
        var complete = false
        val player = AyahSegmentPlayer()
        ShadowMediaPlayer.setCreateListener { m, shadow -> media = m; shadow.seekDelay = -1 }
        try {
            val loop = shadowOf(Looper.getMainLooper())
            val verse = OfflineAyahTimings.get(app).segment("afasy", 1, 2, 837734, 51931)
            assertEquals(AyahSegment(12268, 17749), verse)
            player.start("/offline/001.mp3", 2, { verse }, { counts += it }, { complete = true }, { fail("Audio failed") })
            loop.idle()
            val mediaPlayer = requireNotNull(media)
            val shadow = shadowOf(mediaPlayer)
            assertEquals(src, shadow.dataSource)
            assertEquals(12268, shadow.pendingSeek)
            assertFalse(mediaPlayer.isPlaying)
            shadow.invokeSeekCompleteListener()
            loop.idleFor(5400, TimeUnit.MILLISECONDS)
            assertTrue(counts.isEmpty())
            loop.idleFor(150, TimeUnit.MILLISECONDS)
            assertEquals(listOf(1), counts)
            assertFalse(mediaPlayer.isPlaying)
            assertEquals(12268, shadow.pendingSeek)
            shadow.invokeSeekCompleteListener()
            loop.idleFor(5600, TimeUnit.MILLISECONDS)
            assertEquals(listOf(1, 2), counts)
            assertTrue(complete)
        } finally {
            player.stop()
            ShadowMediaPlayer.setCreateListener(null)
        }
    }

    @Test fun range_choice_displays_the_full_requested_ayah() {
        QuranSurahTextProvider.init(app)
        val vm = TarteeliViewModel(app)
        compose.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { HifzScreen(vm) {} }
                }
            }
        }
        compose.onNodeWithTag("hifz_reciter_Alafasy_128kbps").performClick()
        compose.onNodeWithTag("hifz_surah_1").performClick()
        compose.onNodeWithTag("hifz_range_from").performTextInput("2")
        compose.onNodeWithTag("hifz_range_start").performClick()
        val expected = QuranSurahTextProvider.getAyahsForSurah(1).first { it.numberInSurah == 2 }.text
        compose.onNodeWithTag("hifz_full_ayah_text").assertTextEquals(expected)
        System.setProperty("roborazzi.test.record", "true")
        File("build/visual").mkdirs()
        compose.onRoot().captureRoboImage(filePath = "build/visual/hifz-requested-ayah.png")
    }
}
