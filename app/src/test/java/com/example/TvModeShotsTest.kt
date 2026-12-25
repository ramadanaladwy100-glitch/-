package com.example

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.example.data.tv.TvBackground
import com.example.data.tv.TvDisplayMode
import com.example.data.tv.TvPlayback
import com.example.data.tv.TvSettings
import com.example.ui.screens.TvModeScreen
import com.example.ui.screens.TvModeState
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * لقطات وضع التلفزيون: آية مميزة، أدوات مخفية/ظاهرة، عدة آيات، وضع ليلي،
 * قارئ بدون مزامنة، شاشة الانتظار، ورأسي/أفقي.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], qualifiers = "w840dp-h420dp-land")
class TvModeShotsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val playingState = TvModeState(
        surahName = "البقرة",
        surahNumber = 2,
        ayahNumber = 5,
        totalAyahs = 286,
        reciterName = "الشيخ مشاري راشد العفاسي",
        currentAyah = "أُوْلَٰٓئِكَ عَلَىٰ هُدًى مِّن رَّبِّهِمْ ۖ وَأُوْلَٰٓئِكَ هُمُ ٱلْمُفْلِحُونَ",
        settings = TvSettings(background = TvBackground.MOSQUE, mode = TvDisplayMode.SINGLE),
        playback = TvPlayback(index = 4, playing = true, buffering = false, cachedAyahs = 12, totalAyahs = 286),
        clock = "٥:٣٠ ص",
        hijriDate = "٤ رجب ١٤٤٨ هـ",
        gregorianDate = "2026-12-23\nالأربعاء",
        juz = 1,
        page = 3,
        hizb = 1,
        volume = 9,
        maxVolume = 15,
        controlsVisible = false
    )

    @Test
    fun tv_mode_playing_landscape() {
        composeTestRule.setContent {
            MyApplicationTheme {
                TvModeScreen(state = playingState, onToggleControls = {})
            }
        }
        composeTestRule.onNodeWithTag("tv_mode_screen", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("tv_ayah_text", useUnmergedTree = true).assertExists()
        // الآية لازم تاخد مساحة حقيقية على الشاشة — مش بس تكون موجودة في الشجرة.
        // ده اللي كان بيعدّي والآية متقصّة لصفر بكسل.
        composeTestRule.onNodeWithTag("tv_ayah_text", useUnmergedTree = true)
            .assertHeightIsAtLeast(40.dp)
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/tv-1-playing.png")
    }

    @Test
    fun tv_mode_controls_visible() {
        var visible = true
        composeTestRule.setContent {
            MyApplicationTheme {
                TvModeScreen(
                    state = playingState.copy(controlsVisible = visible),
                    onToggleControls = { visible = !visible }
                )
            }
        }
        composeTestRule.onNodeWithTag("tv_controls", useUnmergedTree = true).assertExists()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/tv-2-controls.png")
        composeTestRule.onNodeWithTag("tv_play_pause", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun tv_mode_multi_ayah() {
        composeTestRule.setContent {
            MyApplicationTheme {
                TvModeScreen(
                    state = playingState.copy(
                        settings = playingState.settings.copy(mode = TvDisplayMode.MULTI),
                        nextAyahs = listOf(
                            "ٱلَّذِينَ يُؤْمِنُونَ بِٱلْغَيْبِ وَيُقِيمُونَ ٱلصَّلَوٰةَ",
                            "وَٱلَّذِينَ يُؤْمِنُونَ بِمَآ أُنزِلَ إِلَيْكَ"
                        )
                    )
                )
            }
        }
        composeTestRule.onNodeWithTag("tv_ayah_text", useUnmergedTree = true).assertExists()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/tv-3-multi.png")
    }

    @Test
    fun tv_mode_night() {
        composeTestRule.setContent {
            MyApplicationTheme {
                TvModeScreen(
                    state = playingState.copy(
                        settings = playingState.settings.copy(night = true, background = TvBackground.EMERALD)
                    )
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/tv-4-night.png")
    }

    @Test
    fun tv_mode_no_sync_reciter() {
        composeTestRule.setContent {
            MyApplicationTheme {
                TvModeScreen(
                    state = playingState.copy(
                        reciterName = "الشيخ إسلام صبحي",
                        noSync = true,
                        settings = playingState.settings.copy(background = TvBackground.ROYAL)
                    )
                )
            }
        }
        composeTestRule.onNodeWithTag("tv_no_sync", useUnmergedTree = true).assertExists()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/tv-5-no-sync.png")
    }

    @Test
    fun tv_mode_waiting_screen() {
        composeTestRule.setContent {
            MyApplicationTheme {
                TvModeScreen(
                    state = playingState.copy(
                        playback = TvPlayback(index = 4, playing = false, buffering = false),
                        settings = playingState.settings.copy(background = TvBackground.SAND)
                    )
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/tv-6-waiting.png")
    }

    @Test
    fun tv_mode_adhan_banner() {
        composeTestRule.setContent {
            MyApplicationTheme {
                TvModeScreen(
                    state = playingState.copy(adhanTitle = "أذان العصر", controlsVisible = false)
                )
            }
        }
        composeTestRule.onNodeWithTag("tv_adhan_banner", useUnmergedTree = true).assertExists()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/tv-8-adhan-banner.png")
    }

    @Test
    fun tv_mode_adhan_banner_with_controls() {
        composeTestRule.setContent {
            MyApplicationTheme {
                TvModeScreen(
                    state = playingState.copy(
                        adhanTitle = "أذان الفجر",
                        controlsVisible = true,
                        settings = playingState.settings.copy(background = TvBackground.BLACK_GOLD)
                    )
                )
            }
        }
        composeTestRule.onNodeWithTag("tv_adhan_banner_text", useUnmergedTree = true).assertExists()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/tv-9-adhan-controls.png")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-port")
    fun tv_mode_portrait() {
        composeTestRule.setContent {
            MyApplicationTheme {
                TvModeScreen(state = playingState.copy(controlsVisible = true))
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/tv-7-portrait.png")
    }
}
