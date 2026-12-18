package com.example

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertCountEquals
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

    /** صورة للشاشة كلها بالUiAutomation — بتشتغل حتى لو فيه حوار مفتوح فوق الشاشة */
    private fun saveScreen(name: String) {
        val bmp = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        save(name, bmp)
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
        saveScreen("ui-wallpaper-screen.png")

        // زرار «المعرض» في شاشة الرئيسية
        rule.onNodeWithTag("wallpaper_gallery_home").performClick()
        rule.waitForIdle()
        // أول صورة في المعرض (معرّفها من WallpaperGallery.items)
        rule.onNodeWithTag("gallery_item_g_wall_ivory_01").assertExists()
        saveScreen("ui-wallpaper-gallery.png")

        // نفتح معاينة ونشوف الأزرار من غير ما نضغطها (مفيش تغيير على الجهاز)
        rule.onNodeWithTag("gallery_item_g_wall_ivory_01").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("preview_apply").assertExists()
        rule.onNodeWithTag("preview_set_device").assertExists()
        rule.onNodeWithTag("preview_save").assertExists()
        rule.onNodeWithTag("preview_back").assertExists()
        // «رجوع» لازم يكون تحفة لوحده تحت زرار خلفية الموبايل، مش فوقه ولا متداخل معاه
        val setDevice = rule.onNodeWithTag("preview_set_device").getUnclippedBoundsInRoot()
        val back = rule.onNodeWithTag("preview_back").getUnclippedBoundsInRoot()
        org.junit.Assert.assertTrue(
            "«رجوع» متداخل مع «تعيين كخلفية للموبايل»: back.top=${back.top} setDevice.bottom=${setDevice.bottom}",
            back.top >= setDevice.bottom - 1.dp
        )
        saveScreen("ui-wallpaper-preview.png")
    }

    /** الدوس على الميدالية في كارت المواقيت يفتح قسم الصلاة على النبي */
    @Test
    fun tapping_the_card_medallion_opens_the_salawat_section() {
        rule.onAllNodes(hasText("المزيد") and hasClickAction()).onFirst().performClick()
        rule.waitForIdle()
        scrollTo("ساعة الصلاة")
        rule.onAllNodesWithText("ساعة الصلاة").onFirst().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("prayer_clock_screen").assertExists()
        saveScreen("ui-clock-with-medallion.png")
        rule.onNodeWithTag("clock_medallion_tap").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("salawat_screen").assertExists()
        saveScreen("ui-salawat-from-medallion.png")
    }

    /** زر الصلاة على النبي: صورة المستخدم ظاهرة في نص الميدالية */
    @Test
    fun the_salawat_button_shows_the_user_calligraphy() {
        rule.onAllNodes(hasText("المزيد") and hasClickAction()).onFirst().performClick()
        rule.waitForIdle()
        scrollTo("الصلاة على النبي")
        rule.onAllNodes(hasText("الصلاة على النبي") and hasClickAction()).onFirst().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("salawat_screen").assertExists()
        rule.onNodeWithTag("salawat_calligraphy").assertExists()
        saveScreen("ui-salawat-button.png")
    }

    /** قسم الويدجت بعد الحذف: تلاتة بس، والودجت اللي المستخدم طلب شيلها مش موجودة */
    @Test
    fun the_widgets_section_keeps_only_the_three_widgets() {
        rule.onAllNodes(hasText("المزيد") and hasClickAction()).onFirst().performClick()
        rule.waitForIdle()
        scrollTo("الويدجت")
        rule.onAllNodes(hasText("الويدجت") and hasClickAction()).onFirst().performClick()
        rule.waitForIdle()
        saveScreen("ui-widgets-after.png")

        rule.onNodeWithTag("widget_card_الصلاة على النبي").assertExists()
        rule.onNodeWithTag("widget_card_آية اليوم").assertExists()
        rule.onNodeWithTag("widget_card_الورد والختمة").assertExists()
        rule.onAllNodesWithTag("widget_card_مواقيت الصلاة").assertCountEquals(0)
        rule.onAllNodesWithTag("widget_card_ساعة الصلاة (صغيرة)").assertCountEquals(0)
        rule.onAllNodesWithTag("widget_card_الساعة الإسلامية").assertCountEquals(0)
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
