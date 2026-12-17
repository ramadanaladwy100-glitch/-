package com.example

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * تنقّل حقيقي جوه التطبيق على أندرويد: بيدوّر على مربع «ساعة الصلاة» في شبكة «المزيد»،
 * يدوس عليه، ويتأكد إن شاشة الساعة ظهرت، ويحفظ صور من الشاشة نفسها.
 * لو المربع مش موجود الاختبار بيفشل.
 */
@RunWith(AndroidJUnit4::class)
class ClockUiDeviceTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun save(name: String, bmp: Bitmap) {
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null) ?: return
        FileOutputStream(File(dir, name)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun scrollTo(text: String) {
        // بنستهدف قائمة «المزيد» نفسها (جوه more_hub) بدل أي عنصر قابل للتمرير
        rule.onAllNodes(hasScrollAction() and hasAnyAncestor(hasTestTag("more_hub")))
            .onFirst()
            .performScrollToNode(hasText(text))
        rule.waitForIdle()
    }

    /** مطابِق بيدوّر على أي عنصر الـtestTag بتاعه بيبدأ بكذا (المعرّفات جاية من الداتا) */
    private fun tagStartsWith(prefix: String) = androidx.compose.ui.test.SemanticsMatcher(
        "TestTag starts with $prefix"
    ) { node ->
        val tag = try {
            node.config[androidx.compose.ui.semantics.SemanticsProperties.TestTag]
        } catch (_: Throwable) {
            null
        }
        tag != null && tag.startsWith(prefix)
    }

    /** الخلفيات: المربع بيفتح الشاشة، والمعرض بيفتح، والمعاينة بتظهر بأزرارها */
    @Test
    fun the_wallpaper_gallery_opens_and_shows_a_preview_with_its_actions() {
        rule.onAllNodesWithText("المزيد").onFirst().performClick()
        rule.waitForIdle()
        scrollTo("الخلفيات والمظهر")
        rule.onAllNodesWithText("الخلفيات والمظهر").onFirst().performClick()
        rule.waitForIdle()

        rule.onNodeWithTag("wallpaper_screen").assertExists()
        save("ui-wallpaper-screen.png", rule.onRoot().captureToImage().asAndroidBitmap())

        // أول زرار «المعرض» في الشاشة
        rule.onAllNodes(tagStartsWith("wallpaper_gallery_")).onFirst().performClick()
        rule.waitForIdle()
        rule.onAllNodes(tagStartsWith("gallery_item_")).onFirst().assertExists()
        save("ui-wallpaper-gallery.png", rule.onRoot().captureToImage().asAndroidBitmap())

        // نفتح معاينة ونشوف الأزرار من غير ما نضغطها (مفيش تغيير على الجهاز)
        rule.onAllNodes(tagStartsWith("gallery_item_")).onFirst().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("preview_apply").assertExists()
        rule.onNodeWithTag("preview_set_device").assertExists()
        rule.onNodeWithTag("preview_save").assertExists()
        save("ui-wallpaper-preview.png", rule.onRoot().captureToImage().asAndroidBitmap())
    }

    @Test
    fun the_wallpaper_and_clock_entries_exist_and_the_clock_screen_opens() {
        // بنضغط عنصر التبويب نفسه (اللي بيتضغط فعلًا) مش عنوان الصفحة
        rule.onAllNodes(hasText("المزيد") and hasClickAction()).onFirst().performClick()
        rule.waitForIdle()

        scrollTo("الخلفيات والمظهر")
        rule.onAllNodesWithText("الخلفيات والمظهر").onFirst().assertExists()
        save("ui-more-wallpapers.png", rule.onRoot().captureToImage().asAndroidBitmap())

        scrollTo("ساعة الصلاة")
        rule.onAllNodesWithText("ساعة الصلاة").onFirst().assertExists()
        save("ui-more-clock-tile.png", rule.onRoot().captureToImage().asAndroidBitmap())

        rule.onAllNodesWithText("ساعة الصلاة").onFirst().performClick()
        rule.waitForIdle()
        rule.waitUntil(timeoutMillis = 20_000) {
            rule.onAllNodesWithTag("clock_design").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("clock_design").assertExists()
        save("ui-clock-screen.png", rule.onRoot().captureToImage().asAndroidBitmap())
    }
}
