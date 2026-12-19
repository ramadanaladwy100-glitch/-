package com.example

import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * الشاشات الأربعة الباقية من الجولة: الرئيسية (العدّاد حيّ)، الأذكار (العدّاد بيزوّد)،
 * القبلة (الزاوية والمسافة)، والختمة (الخطة ظاهرة). بتحفظ صورة من كل شاشة،
 * وبتطبع أرقام حقيقية في السجل عشان الدليل يبقى مقروء مش مجرد «فتحت».
 */
@RunWith(AndroidJUnit4::class)
class RoundThreeDeviceTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun saveScreen(name: String) {
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null) ?: return
        Thread.sleep(600)
        // صورة من شجرة الواجهة نفسها — لقطة الشاشة من الديسپلاي على المحاكي بتطلع متأخرة بفريم
        val bmp = try {
            rule.onRoot().captureToImage().asAndroidBitmap()
        } catch (t: Throwable) {
            InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        } ?: return
        FileOutputStream(File(dir, name)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun openMore() {
        rule.onNodeWithTag("nav_tab_more").performClick()
        rule.waitForIdle()
    }

    private fun scrollMoreTo(text: String) {
        rule.onAllNodes(hasScrollAction() and hasAnyAncestor(hasTestTag("more_hub")))
            .onFirst()
            .performScrollToNode(hasText(text))
        rule.waitForIdle()
    }

    private fun textsWhere(predicate: (String) -> Boolean): List<String> {
        val matcher = SemanticsMatcher("text match") { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.any { predicate(it.text) } == true
        }
        return rule.onAllNodes(matcher).fetchSemanticsNodes().map { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.joinToString(" | ") { it.text } ?: ""
        }
    }

    private fun textsWithTagPrefix(prefix: String): List<String> {
        val matcher = SemanticsMatcher("tag prefix") { node ->
            (node.config.getOrNull(SemanticsProperties.TestTag) ?: "").startsWith(prefix)
        }
        return rule.onAllNodes(matcher).fetchSemanticsNodes().map { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: ""
        }
    }


    /** ارتفاع النص بالـdp: سطر واحد ≈ 16dp، سطرين ≈ 32dp */
    private fun lineHeights(matcher: SemanticsMatcher): List<Float> {
        val d = InstrumentationRegistry.getInstrumentation().targetContext.resources.displayMetrics.density
        return rule.onAllNodes(matcher).fetchSemanticsNodes().map { it.boundsInRoot.height / d }
    }

    private val countdownMatcher = SemanticsMatcher("countdown") { node ->
        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text.startsWith("باقي") } == true
    }

    private val chipTimeMatcher = SemanticsMatcher("chip time") { node ->
        node.config.getOrNull(SemanticsProperties.Text)?.any {
            it.text.contains(":") && (it.text.endsWith("\u00A0ص") || it.text.endsWith("\u00A0م"))
        } == true
    }

    private fun assertOneLine(what: String, matcher: SemanticsMatcher) {
        val heights = lineHeights(matcher)
        println("LINE-HEIGHT $what: $heights")
        assertTrue("$what مش موجود", heights.isNotEmpty())
        val max = heights.max()
        assertTrue("$what اتقسم على أكتر من سطر (أطول نص $max dp)", max < 24f)
    }

    private fun tagsPresent(candidates: List<String>): List<String> = candidates.filter { tag ->
        rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
    }

    /** الرئيسية: «الصلاة القادمة» والعدّاد بيتغيّر لوحده */
    @Test
    fun the_home_countdown_moves_by_itself() {
        rule.onNodeWithTag("nav_tab_home").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("home_screen").assertExists()

        val t0 = textsWhere { it.startsWith("باقي") }
        saveScreen("ui-home-t0.png")
        Thread.sleep(6000)
        val t6 = textsWhere { it.startsWith("باقي") }
        saveScreen("ui-home-t6.png")

        println("HOME-COUNTDOWN: t0=$t0 t6=$t6")
        assertTrue("مفيش عدّاد تنازلي في الرئيسية", t0.isNotEmpty())
        assertTrue("العدّاد مش بيتحرك: $t0 == $t6", t0 != t6)
        // مفيش كسر جوه الوحدة ولا في الشرائح، على أضيق عرض عندنا (320dp)
        assertOneLine("countdown-320dp", countdownMatcher)
        assertOneLine("chips-320dp", chipTimeMatcher)
    }

    /** الأذكار: الشاشة بتفتح بأقسامها وتنبيهاتها، والدوس على العدّاد بيزوّده */
    @Test
    fun the_azkar_screen_counts() {
        rule.onNodeWithTag("nav_tab_azkar").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("azkar_screen").assertExists()
        rule.onNodeWithTag("azkar_icon_grid").assertExists()
        rule.onNodeWithTag("azkar_reminders").assertExists()
        saveScreen("ui-azkar.png")

        rule.onNodeWithTag("azkar_cat_1").performClick()
        rule.waitForIdle()
        saveScreen("ui-azkar-cat1.png")

        // أزرار العدّ جوّه قائمة طويلة — بننزل بيها لحد ما تظهر
        var before = textsWithTagPrefix("azkar_count_btn_")
        var swipes = 0
        while (before.isEmpty() && swipes < 5) {
            rule.onNodeWithTag("azkar_screen").performTouchInput { swipeUp() }
            rule.waitForIdle()
            swipes++
            before = textsWithTagPrefix("azkar_count_btn_")
        }
        println("AZKAR-SWIPES: $swipes")
        rule.onAllNodes(SemanticsMatcher("count button") { node ->
            (node.config.getOrNull(SemanticsProperties.TestTag) ?: "").startsWith("azkar_count_btn_")
        }).onFirst().performClick()
        rule.waitForIdle()
        val after = textsWithTagPrefix("azkar_count_btn_")
        saveScreen("ui-azkar-counted.png")

        println("AZKAR-COUNT: before=$before after=$after")
        assertTrue("مفيش أزرار عدّ في الأذكار", before.isNotEmpty())
        assertTrue("العدّاد مازادش: $before == $after", before != after)
    }

    /** القبلة: الشاشة بتفتح بزاوية القبلة والمسافة */
    @Test
    fun the_qibla_screen_shows_the_bearing() {
        openMore()
        scrollMoreTo("القبلة")
        rule.onAllNodes(hasText("القبلة") and hasClickAction()).onFirst().performClick()
        rule.waitForIdle()

        val bearing = textsWhere { it.contains("من الشمال") }
        val distance = textsWhere { it.contains("المسافة إلى مكة") }
        saveScreen("ui-qibla.png")
        println("QIBLA-TEXT: bearing=$bearing distance=$distance")
        assertTrue("شاشة القبلة مفتحتش (مفيش زاوية)", bearing.isNotEmpty())
        assertTrue("مفيش مسافة لمكة", distance.isNotEmpty())
    }

    /** الختمة: شاشة الورد والختمة بتفتح وبتورّي الخطة أو تقدّمها */
    @Test
    fun the_khatma_plan_screen_opens() {
        openMore()
        scrollMoreTo("الورد والختمة")
        rule.onAllNodes(hasText("الورد والختمة") and hasClickAction()).onFirst().performClick()
        rule.waitForIdle()

        val present = tagsPresent(
            listOf(
                "khatma_start_btn", "khatma_days_input", "khatma_preview",
                "khatma_today_card", "khatma_progress_text", "khatma_again_btn"
            )
        )
        saveScreen("ui-khatma.png")
        println("KHATMA-TAGS: $present")
        assertTrue("شاشة الختمة مفتحتش (مفيش خطة ولا زرار بدء)", present.isNotEmpty())
    }

    /** الرئيسية بعرض موبايله 360dp: الشرائح والعدّاد سطر واحد برضه */
    @Test
    fun the_home_stays_on_one_line_at_the_user_width() {
        rule.onNodeWithTag("nav_tab_home").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("home_screen").assertExists()
        val w = InstrumentationRegistry.getInstrumentation().targetContext.resources.displayMetrics
        println("HOME-WIDTH: ${w.widthPixels}px ${w.densityDpi}dpi = ${w.widthPixels / w.density}dp")
        saveScreen("ui-home-user-width.png")
        assertOneLine("countdown-user-width", countdownMatcher)
        assertOneLine("chips-user-width", chipTimeMatcher)
    }
}
