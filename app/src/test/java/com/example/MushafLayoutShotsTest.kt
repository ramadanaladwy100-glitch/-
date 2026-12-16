package com.example

import android.app.Application
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.RubBoundaryToast
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * لقطات إثبات لشكل قارئ المصحف:
 * 1) صفحة 94 الزوجية والشريط السفلي ظاهر — لازم النص كامل مش مغطى.
 * 2) نفس الصفحة والشريط مخفي.
 * 3) المربع الأسود عند نص الحزب — لازم يبان 1/2 و«نصف الحزب N».
 * 4) الثلاث حالات (ربع / نص / ثلاثة أرباع) جنب بعض.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [28])
class MushafLayoutShotsTest {
    @Before fun enableRecording() {
        System.setProperty("roborazzi.test.record", "true")
        java.io.File("build/visual").mkdirs()
    }

    @get:Rule val composeTestRule = createComposeRule()

    private fun copyFixtures(app: Application, pages: List<Int>) {
        val dir = java.io.File(app.filesDir, "madinah_svg")
        dir.mkdirs()
        for (p in pages) {
            val name = "%03d.svg".format(java.util.Locale.ROOT, p)
            val src = java.io.File("/tmp/madinah/$name")
            if (src.exists()) src.copyTo(java.io.File(dir, name), overwrite = true)
        }
    }

    @Test fun page94_toolbar_shown_and_hidden() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        com.example.data.quran.QuranSurahTextProvider.init(app)
        copyFixtures(app, listOf(93, 94, 95))
        app.getSharedPreferences("tarteeli_mushaf", android.content.Context.MODE_PRIVATE).edit()
            .putInt("last_page", 94)
            .putBoolean("download_prompt_seen", true)
            .apply()
        val manager = com.example.data.mushaf.MushafPdfManager(app)
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { com.example.ui.components.MushafPdfViewer(manager) }
                }
            }
        }
        composeTestRule.waitForIdle()
        Thread.sleep(4000)
        // سيب مربع الربع يختفي (بيظهر ثانية) قبل لقطة الشكل
        composeTestRule.mainClock.advanceTimeBy(2000)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mushaf_bottom_menu").assertExists()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/mushaf-360-page94-toolbar-shown.png")

        composeTestRule.onRoot().performTouchInput {
            click(androidx.compose.ui.geometry.Offset(center.x, center.y * 0.6f))
        }
        // الضغطة الواحدة بتوصل بعد مدة انتظار الضغطة المزدوجة.
        composeTestRule.mainClock.advanceTimeBy(1000)
        Thread.sleep(700)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mushaf_bottom_menu").assertDoesNotExist()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/mushaf-360-page94-toolbar-hidden.png")
    }

    @Test fun rub_toast_half_hizb_on_real_page() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        com.example.data.quran.QuranSurahTextProvider.init(app)
        copyFixtures(app, listOf(7))
        val pages = com.example.data.mushaf.MadinahSvgPages(app)
        val bmp = pages.render(7, 1400)
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { PageWithToast(bmp, 7, Modifier.fillMaxSize()) }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/mushaf-360-rub-toast-half-hizb.png")
    }

    @Test fun rub_toast_three_fractions_on_real_pages() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        com.example.data.quran.QuranSurahTextProvider.init(app)
        copyFixtures(app, listOf(5, 7, 9))
        val pages = com.example.data.mushaf.MadinahSvgPages(app)
        val b5 = pages.render(5, 1400)
        val b7 = pages.render(7, 1400)
        val b9 = pages.render(9, 1400)
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface {
                        Column(Modifier.fillMaxSize().background(Color(0xFFE9F2EA))) {
                            PageWithToast(b5, 5, Modifier.weight(1f))
                            PageWithToast(b7, 7, Modifier.weight(1f))
                            PageWithToast(b9, 9, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/mushaf-360-rub-toast-fractions.png")
    }
}

@Composable
private fun PageWithToast(bmp: android.graphics.Bitmap?, page: Int, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().background(Color(0xFFE9F2EA))) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "صفحة المصحف $page",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
        RubBoundaryToast(
            page = page,
            forceShow = true,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp)
        )
    }
}
