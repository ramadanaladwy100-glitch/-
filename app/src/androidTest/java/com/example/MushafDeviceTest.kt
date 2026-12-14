package com.example

import android.graphics.Bitmap
import android.content.Context
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.mushaf.MushafPdfManager
import com.example.data.quran.QuranSurahTextProvider
import com.example.ui.components.MushafPdfViewer
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class MushafDeviceTest {
    @get:Rule val compose = createComposeRule()
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun check(page: Int) {
        val file = File(ctx.filesDir, "mushaf_hafs.pdf")
        if (file.length() != 66_264_063L) {
            InstrumentationRegistry.getInstrumentation().context.assets.open("mushaf-fixture.pdf").use { src ->
                file.outputStream().use { src.copyTo(it) }
            }
        }
        QuranSurahTextProvider.init(ctx)
        ctx.getSharedPreferences("tarteeli_mushaf", Context.MODE_PRIVATE).edit()
            .putInt("last_page", page).putBoolean("night_mode", false).apply()
        val manager = MushafPdfManager(ctx)
        val bmp = requireNotNull(manager.renderPage(page, 880))
        assertTrue("Cropped bitmap is the wrong size", bmp.width == 880 && bmp.height in 400..1400)
        bmp.recycle()
        compose.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { MushafPdfViewer(manager, jumpToPage = page) }
                }
            }
        }
        compose.waitUntil(25_000) {
            compose.onAllNodesWithContentDescription("صفحة المصحف $page").fetchSemanticsNodes().isNotEmpty()
        }
        val shot = compose.onRoot().captureToImage().asAndroidBitmap()
        File(ctx.getExternalFilesDir(null), "mushaf-$page.png").outputStream().use {
            shot.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
    @Test fun opening() = check(1)
    @Test fun surahStart() = check(293)
    @Test fun leftPage() = check(93)
    @Test fun rightPage() = check(94)
    @Test fun lastPage() = check(604)
}
