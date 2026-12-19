package com.example

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.more.TarteeliClockWidgetProvider
import com.example.data.theme.WallpaperScreen
import com.example.data.theme.WallpaperStore
import com.example.ui.clock.TarteeliClockDesign
import com.example.ui.components.WallpaperBox
import com.example.ui.screens.FeatureGrid
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TarteeliViewModel
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Calendar

/** أسماء الأيقونات على الخلفية + ويدجت الساعة من نفس رسمة الكارت. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xhdpi")
class RoundFiveShotsTest {
    @get:Rule val composeTestRule = createComposeRule()

    @Before fun setup() {
        System.setProperty("roborazzi.test.record", "true")
        File("build/visual").mkdirs()
    }

    private fun app(): Application = ApplicationProvider.getApplicationContext()

    private fun grid() {
        val vm = TarteeliViewModel(app())
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    WallpaperBox(WallpaperScreen.HOME) {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            FeatureGrid(vm, {}, wallpaperScreen = WallpaperScreen.HOME)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun labels_stay_readable_on_a_light_wallpaper() {
        WallpaperStore.setSelected(app(), WallpaperScreen.HOME, "g:wall_ivory_01")
        assertTrue("الخلفية دي فاتحة", WallpaperStore.isLightBackground(app(), WallpaperScreen.HOME))
        grid()
        composeTestRule.onRoot().captureRoboImage("build/visual/labels-on-light-wallpaper.png")
    }

    @Test
    fun labels_stay_readable_on_a_dark_wallpaper() {
        WallpaperStore.setSelected(app(), WallpaperScreen.HOME, "g:wall_sea_03")
        assertFalse("الخلفية دي غامقة", WallpaperStore.isLightBackground(app(), WallpaperScreen.HOME))
        grid()
        composeTestRule.onRoot().captureRoboImage("build/visual/labels-on-dark-wallpaper.png")
    }

    @Test
    fun without_a_wallpaper_the_labels_keep_the_theme_colour() {
        WallpaperStore.reset(app(), WallpaperScreen.HOME)
        grid()
        composeTestRule.onRoot().captureRoboImage("build/visual/labels-no-wallpaper.png")
    }

    @Test
    fun the_clock_widget_bitmap_comes_from_the_in_app_design() {
        val ctx = app()
        // نجهّز مواقيت ومكان زي اللي على موبايله، عشان الصورة تبان ببيانات حقيقية
        com.example.data.more.MoreStore.savePrayerTimes(
            ctx,
            listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"),
            listOf(5, 6, 11, 14, 16, 18),
            listOf(13, 46, 52, 40, 59, 22)
        )
        com.example.data.more.MoreStore.saveLocationLabel(ctx, "طنطا")
        val widget = TarteeliClockWidgetProvider.renderDesign(ctx, 800, 534)
        assertNotNull("الويدجت لازم يترسم من نفس تصميم الكارت", widget)
        assertEquals(800, widget!!.width)
        File("build/visual/widget-clock-from-design.png").outputStream().use {
            widget.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }

        // نفس ترتيب اللصقة على اللانشر: الصورة، وفوقها الميدالية في الجنب الفاضي
        val composed = android.graphics.Bitmap.createBitmap(widget.width, widget.height, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(composed)
        c.drawBitmap(widget, 0f, 0f, null)
        val med = androidx.core.content.res.ResourcesCompat.getDrawable(ctx.resources, R.drawable.medallion, null)
        assertNotNull("صورة الميدالية لازم تكون موجودة", med)
        val density = ctx.resources.displayMetrics.density
        val size = (86 * density).toInt()
        val left = widget.width - (26 * density).toInt() - size
        val top = (22 * density).toInt()
        med!!.setBounds(left, top, left + size, top + size)
        med.draw(c)
        File("build/visual/widget-clock-with-medallion.png").outputStream().use {
            composed.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }

        val now = Calendar.getInstance()
        val card = TarteeliClockDesign.render(
            ctx, 800,
            TarteeliClockDesign.Model(
                hour24 = now.get(Calendar.HOUR_OF_DAY),
                minute = now.get(Calendar.MINUTE),
                second = now.get(Calendar.SECOND),
                gregorian = TarteeliClockDesign.gregorian(now),
                hijri = "",
                nextName = "العصر",
                countdown = "1:20:00",
                times = listOf("5:06" to "ص", "6:20" to "ص", "11:52" to "ص", "2:40" to "م", "4:59" to "م"),
                city = "طنطا"
            )
        )
        assertNotNull(card)
        File("build/visual/widget-clock-in-app-card.png").outputStream().use {
            card!!.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun the_clock_widget_layout_has_the_medallion() {
        val ctx = app()
        val view = android.view.LayoutInflater.from(ctx)
            .inflate(R.layout.widget_tarteeli_clock, null)
        val medallion = view.findViewById<android.view.View>(R.id.tw_medallion)
        assertNotNull("الميدالية لازم تكون في لصقة الويدجت", medallion)
        assertTrue("الميدالية ImageView", medallion is android.widget.ImageView)
        val drawable = androidx.core.content.res.ResourcesCompat.getDrawable(ctx.resources, R.drawable.medallion, null)
        assertNotNull("صورة الميدالية لازم تكون في التطبيق", drawable)
    }
}
