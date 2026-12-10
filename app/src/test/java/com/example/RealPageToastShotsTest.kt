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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.MushafBookmarkRibbon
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
 * لقطة للمربع الأسود فوق صفحة مصحف حقيقية (آيات فعلية من صفحات المدينة)،
 * عشان المستخدم يشوف الشكل النهائي على الصفحة نفسها مش على خلفية بيضا.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [28])
class RealPageToastShotsTest {
    @Before fun enableRecording() {
        System.setProperty("roborazzi.test.record", "true")
        java.io.File("build/visual").mkdirs()
    }

    @get:Rule val composeTestRule = createComposeRule()

    private fun copyPages(app: Application) {
        val dir = java.io.File(app.filesDir, "madinah_svg")
        dir.mkdirs()
        for (p in listOf("022", "029", "050")) {
            val src = java.io.File("/tmp/madinah/$p.svg")
            if (src.exists()) src.copyTo(java.io.File(dir, "$p.svg"), overwrite = true)
        }
    }

    @Test fun toast_on_real_page() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        com.example.data.quran.QuranSurahTextProvider.init(app)
        copyPages(app)
        val pages = com.example.data.mushaf.MadinahSvgPages(app)
        val b29 = pages.render(29, 1400)
        val b22 = pages.render(22, 1400)
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface {
                        Column(Modifier.fillMaxSize().background(Color(0xFFE9F2EA))) {
                            RealPageWithToast(b29, 29, Modifier.weight(1f))
                            RealPageWithToast(b22, 22, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/toast-on-real-page.png")
    }
}

@Composable
private fun RealPageWithToast(bmp: android.graphics.Bitmap?, page: Int, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().background(Color.White)) {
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
        MushafBookmarkRibbon(visible = true, modifier = Modifier.align(Alignment.TopStart))
    }
}
