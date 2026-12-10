package com.example

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import com.example.data.quran.QuranRub
import com.example.data.quran.QuranSurahTextProvider
import com.example.ui.components.DedicationSplash
import com.example.ui.components.MushafBookmarkRibbon
import com.example.ui.components.RubBoundaryToast
import com.example.ui.components.QuranBookPageView
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.QuranReadingMode
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** أرباع الأحزاب: فحص الجدول + لقطات علامة الجناب وتنبيه بداية الربع. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxxhdpi", sdk = [36])
class RubShotsTest {
    @get:Rule val composeTestRule = createComposeRule()

    @Before fun setup() {
        System.setProperty("roborazzi.test.record", "true")
        File("build/visual").mkdirs()
    }

    private fun shoot(name: String) {
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/$name")
    }

    @Test fun rub_data_checks() {
        val pages = QuranRub.pagesSnapshot()
        assertEquals(240, pages.size)
        assertTrue(pages.zipWithNext().all { (a, b) -> a <= b })
        assertEquals(1, pages.first())
        assertEquals(599, pages.last()) // آخر ربع في المصحف
        assertTrue(pages.all { it in 1..604 })
        // بدايات الأجزاء لازم تطابق قائمة الأجزاء المدمجة في التطبيق
        for (juz in com.example.data.quran.QuranDataProvider.juzList) {
            val q = 8 * (juz.number - 1) + 1
            assertEquals("بداية الجزء ${juz.number}", juz.startPage, pages[q - 1])
            val mark = QuranRub.markAtPage(juz.startPage)
            assertNotNull("الجزء ${juz.number} مش معروف كبداية ربع", mark)
            assertEquals("الجزء ${QuranRub.ar(juz.number)}", mark!!.label)
        }
        assertEquals("الجزء 1", QuranRub.markAtPage(1)!!.label)
        assertEquals("ربع الحزب 1", QuranRub.markAtPage(5)!!.label)
        assertEquals("نصف الحزب 1", QuranRub.markAtPage(7)!!.label)
        assertEquals("ثلاثة أرباع الحزب 1", QuranRub.markAtPage(9)!!.label)
        assertEquals("الحزب 2", QuranRub.markAtPage(11)!!.label)
        assertEquals("الجزء 2", QuranRub.markAtPage(22)!!.label)
        assertNull(QuranRub.markAtPage(6))
        // الحزب الحالي للصفحة اللي في النص
        assertEquals(1, QuranRub.hizbAtPage(1))
        assertEquals(1, QuranRub.hizbAtPage(4))
        assertEquals(2, QuranRub.hizbAtPage(11))
        assertEquals("نصف الحزب 1", QuranRub.quarterNameAtPage(8))
        assertEquals(1, QuranRub.juzAtPage(21))
        assertEquals(2, QuranRub.juzAtPage(22))
    }

    @Test fun rub_markers_demo() {
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface {
                        Column(
                            modifier = Modifier.fillMaxSize().background(Color(0xFFF7F2E7)),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .padding(10.dp)
                                            .background(Color.White, RoundedCornerShape(6.dp))
                                    ) {
                                        Text(
                                            "صفحة المصحف",
                                            color = Color(0xFF9E9E9E),
                                            fontSize = 12.sp,
                                            modifier = Modifier.align(Alignment.Center)
                                        )
                                    }
                                    MushafBookmarkRibbon(visible = false, modifier = Modifier.fillMaxHeight())
                                }
                                RubBoundaryToast(
                                    page = 29,
                                    forceShow = true,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .padding(10.dp)
                                            .background(Color.White, RoundedCornerShape(6.dp))
                                    ) {
                                        Text(
                                            "صفحة المصحف",
                                            color = Color(0xFF9E9E9E),
                                            fontSize = 12.sp,
                                            modifier = Modifier.align(Alignment.Center)
                                        )
                                    }
                                    MushafBookmarkRibbon(visible = true, modifier = Modifier.fillMaxHeight())
                                }
                                RubBoundaryToast(
                                    page = 22,
                                    forceShow = true,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }
                    }
                }
            }
        }
        shoot("rub-markers.png")
    }

    @Test fun rub_text_page_footer() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        QuranSurahTextProvider.init(app)
        val page = QuranSurahTextProvider.getPage(22)
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface {
                        QuranBookPageView(
                            page = page,
                            readingMode = QuranReadingMode.LIGHT,
                            fontSizeSp = 18f,
                            onAyahClick = {},
                            highlightAyahGlobal = null
                        )
                    }
                }
            }
        }
        shoot("rub-text-page.png")
    }

    @Test fun dedication_splash() {
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { DedicationSplash(onDone = {}) }
                }
            }
        }
        shoot("dedication-splash.png")
    }

    @Test fun mushaf_index_table() {
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface {
                        com.example.ui.screens.MushafIndexTable(currentPage = 22, onJump = {})
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filePath = "build/visual/mushaf-index-table.png")
    }
}
