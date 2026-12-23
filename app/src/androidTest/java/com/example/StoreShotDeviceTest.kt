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
 * لقطات حقيقية من التطبيق لعرض المتجر: بيصوّر شاشات التطبيق نفسها على الجهاز بالحجم الكبير.
 * مش بيفشل لو شاشة معينة مش متاحة — بيكمّل ويطبع اللي اتقفل.
 */
@RunWith(AndroidJUnit4::class)
class StoreShotDeviceTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun save(name: String) {
        val bmp: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null) ?: return
        FileOutputStream(File(dir, name)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("STORE-SHOT: $name ${bmp.width}x${bmp.height}")
    }

    /** رجوع للنافذة الرئيسية بين الشاشات: شاشة القبلة نافذة كاملة بتقفل الطريق على اللي بعدها */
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
            println("STORE-SHOT-FAILED: $name ${t.javaClass.simpleName} ${t.message}")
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
    fun capture_the_store_screens() {
        shot("store-01-home") {
            rule.onNodeWithTag("nav_tab_home").performClick()
            rule.waitForIdle()
            Thread.sleep(1500)
            // بانر «أهلاً بك» و«شكل التطبيق» فوق: نـscroll لكارت مواقيت الصلاة عشان يبقى هو أول حاجة
            try {
                rule.onAllNodes(hasScrollAction()).onFirst()
                    .performScrollToNode(hasText("الصلاة القادمة"))
                rule.waitForIdle()
                Thread.sleep(1200)
            } catch (_: Throwable) {
            }
        }
        shot("store-02-adhan") {
            rule.onNodeWithTag("nav_tab_adhan").performClick()
            rule.waitForIdle()
            Thread.sleep(2000)
        }
        // شاشة الإقامة/المؤذن بدل كارت تحذير البطارية
        shot("store-02b-iqama") {
            rule.onAllNodes(hasText("الإقامة") and hasClickAction()).onFirst().performClick()
            rule.waitForIdle()
            Thread.sleep(2000)
        }
        shot("store-02c-adhan-play") {
            for (label in listOf("تشغيل", "استماع", "تجربة الصوت", "معاينة")) {
                if (rule.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty()) {
                    rule.onAllNodesWithText(label).onFirst().performClick()
                    rule.waitForIdle()
                    Thread.sleep(3000)
                    break
                }
            }
        }
        goBack()
        goBack()
        shot("store-03-azkar") {
            rule.onNodeWithTag("nav_tab_azkar").performClick()
            rule.waitForIdle()
            Thread.sleep(1500)
        }
        shot("store-04-qibla") {
            openMoreTile("القبلة")
            Thread.sleep(1500)
        }
        goBack()
        goBack()
        shot("store-05-khatma") {
            openMoreTile("الورد والختمة")
            Thread.sleep(1500)
        }
        goBack()
        shot("store-06-mushaf") {
            rule.onNodeWithTag("nav_tab_quran").performClick()
            rule.waitForIdle()
            Thread.sleep(2500)
            // حوار «نزّل المصحف كامل؟» بيغطي الصفحة: نقفله بـ«بعدين» قبل اللقطة
            for (label in listOf("بعدين", "بعدًا", "لاحقًا", "إغلاق")) {
                if (rule.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty()) {
                    rule.onAllNodesWithText(label).onFirst().performClick()
                    rule.waitForIdle()
                    Thread.sleep(1200)
                    break
                }
            }
            Thread.sleep(1200)
        }
        goBack()
        shot("store-07-tasbih") {
            openMoreTile("السبحة")
            Thread.sleep(1500)
        }
    }
}
