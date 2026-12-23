package com.example

import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * لقطات حقيقية من الجهاز بالثيم الجديد «فاتح عصري»: الرئيسية + الشاشات الداخلية
 * (الحديث والسيرة، المكتبة، الورد والختمة، القبلة) عشان الكاتب يكمل تخطيط الكروت.
 */
@RunWith(AndroidJUnit4::class)
class CreamScreensDeviceTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun save(name: String) {
        val bmp: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null) ?: return
        FileOutputStream(File(dir, name)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("CREAM-SHOT: $name ${bmp.width}x${bmp.height}")
    }

    private fun goBack() {
        try {
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            rule.waitForIdle()
            Thread.sleep(800)
        } catch (_: Throwable) {
        }
    }

    private fun shot(name: String, block: () -> Unit) {
        try {
            block()
            rule.waitForIdle()
            Thread.sleep(1200)
            save(name)
        } catch (t: Throwable) {
            println("CREAM-SHOT-FAILED: $name ${t.javaClass.simpleName} ${t.message}")
        }
    }

    private fun openMoreTile(label: String) {
        rule.onNodeWithTag("nav_tab_more").performClick()
        rule.waitForIdle()
        rule.onAllNodes(hasScrollAction() and hasAnyAncestor(hasTestTag("more_hub")))
            .onFirst()
            .performScrollToNode(hasText(label))
        rule.waitForIdle()
        rule.onAllNodes(hasText(label) and hasClickAction()).onFirst().performClick()
        rule.waitForIdle()
    }

    @Test
    fun capture_the_cream_screens() {
        shot("cream-01-home") {
            rule.onNodeWithTag("nav_tab_home").performClick()
            rule.waitForIdle()
            Thread.sleep(1500)
            // شريحة الثيم الرابع في «شكل التطبيق»
            val chips = rule.onAllNodesWithText("فاتح عصري", substring = true).fetchSemanticsNodes()
            if (chips.isNotEmpty()) {
                rule.onAllNodesWithText("فاتح عصري", substring = true).onFirst().performClick()
                rule.waitForIdle()
                Thread.sleep(1800)
            }
        }
        // لقطة تانية من أول الشاشة (scroll 0) عشان الهيدر «أهلاً يا رمضان» يبان
        shot("cream-00-home-top") {
            rule.onRoot().performTouchInput {
                swipe(start = center.copy(y = center.y - 300f), end = center.copy(y = center.y + 500f), durationMillis = 400)
            }
            rule.waitForIdle()
            Thread.sleep(1200)
        }
        shot("cream-01b-home") {
            rule.onRoot().performTouchInput {
                swipe(start = center, end = center.copy(y = center.y - 430f), durationMillis = 400)
            }
            rule.waitForIdle()
            Thread.sleep(1200)
        }
        shot("cream-02-hadith") {
            openMoreTile("الحديث والسيرة")
            Thread.sleep(2200)
        }
        goBack()
        shot("cream-03-library") {
            openMoreTile("المكتبة")
            Thread.sleep(2200)
        }
        goBack()
        shot("cream-04-khatma") {
            openMoreTile("الورد والختمة")
            Thread.sleep(2200)
        }
        goBack()
        goBack()
        // الإعدادات بتتفتح من أيقونة جوه كارت المواقيت (مش من شبكة المزيد)
        shot("cream-05-settings") {
            rule.onNodeWithTag("nav_tab_home").performClick()
            rule.waitForIdle()
            Thread.sleep(1200)
            rule.onAllNodes(hasTestTag("prayer_settings_icon_button"), useUnmergedTree = true).onFirst().performClick()
            rule.waitForIdle()
            Thread.sleep(2000)
        }
        goBack()
        shot("cream-06-qibla") {
            openMoreTile("القبلة")
            Thread.sleep(2200)
        }
    }
}
