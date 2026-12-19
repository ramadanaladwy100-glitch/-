package com.example

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.data.model.Ayah
import com.example.data.quran.AyahImageRenderer
import com.example.ui.components.ShareAyahDialog
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** «شارك الآية كصورة»: الصورة ملف PNG حقيقي بيقدر أي تطبيق تاني يستقبله. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xhdpi")
class AyahImageShareTest {
    @get:Rule val composeTestRule = createComposeRule()

    @Before fun setup() {
        System.setProperty("roborazzi.test.record", "true")
        File("build/visual").mkdirs()
    }

    private fun ayah() = Ayah(
        numberInSurah = 6,
        globalNumber = 5958,
        surahNumber = 94,
        surahName = "الشرح",
        text = "إِنَّ مَعَ الْعُسْرِ يُسْرًا",
        cleanText = "ان مع العسر يسرا",
        page = 596,
        juz = 30,
        hizb = 60,
        tafsir = ""
    )

    @Test
    fun renders_a_real_png_that_another_app_can_open() {
        val ctx = RuntimeEnvironment.getApplication()
        val bmp = AyahImageRenderer.bitmap(
            ctx,
            ayahText = ayah().text,
            surahName = ayah().surahName,
            ayahNumber = ayah().numberInSurah,
            backgroundRes = R.drawable.wall_sea_03,
            quranFontId = "scheherazade"
        )
        assertNotNull("الصورة لازم تترسم", bmp)
        assertEquals(1080, bmp!!.width)
        assertEquals(1080, bmp.height)

        val file = AyahImageRenderer.save(ctx, bmp)
        assertNotNull("الملف لازم يتكتب", file)
        assertTrue("حجم الملف مش صغير", file!!.length() > 5_000)

        // نقرا الملف من جديد زي أي تطبيق تاني
        val decoded = BitmapFactory.decodeFile(file.absolutePath)
        assertNotNull("الملف لازم يتفك كصورة", decoded)
        assertEquals(1080, decoded!!.width)

        // مش لون واحد: فيها نص وإطار
        val colours = HashSet<Int>()
        var y = 0
        while (y < 1080) {
            var x = 0
            while (x < 1080) {
                colours.add(decoded.getPixel(x, y))
                x += 36
            }
            y += 36
        }
        assertTrue("الصورة فيها تفاصيل مش لون واحد (${colours.size} لون)", colours.size > 30)

        // النص نفسه باين: بكسلات فاتحة كتير في نص الصورة (نص الآية أبيض)
        var light = 0
        var yy = 300
        while (yy < 720) {
            var xx = 100
            while (xx < 980) {
                val px = decoded.getPixel(xx, yy)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                if (r > 190 && g > 190 && b > 190) light++
                xx += 4
            }
            yy += 4
        }
        assertTrue("لازم يكون فيه نص أبيض واضح في وسط الصورة (طلع $light بكسل)", light > 400)

        // Intent حقيقي بيشيل الصورة، والـURI بيتقرا من بره التطبيق
        val intent = AyahImageRenderer.share(ctx, file)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("image/png", intent.type)
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        @Suppress("DEPRECATION")
        val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        assertNotNull("لازم يكون فيه URI للصورة", uri)
        assertTrue("URI لازم يكون content://", uri.toString().startsWith("content://"))
        val bytes = ctx.contentResolver.openInputStream(uri!!)!!.use { it.readBytes() }
        assertTrue("اللي بيقرا الـURI لازم يلاقي صورة PNG (${bytes.size} بايت)", bytes.size > 5_000)
        assertTrue("الملف لازم يبدأ بعلامة PNG", bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte())

        file.copyTo(File("build/visual/ayah-share-sample.png"), overwrite = true)

        // نفس الآية على خلفية فيها خط مرسوم — التمويه لازم يمنع النص المزدوج
        val onTextWallpaper = AyahImageRenderer.bitmap(
            ctx,
            ayahText = ayah().text,
            surahName = ayah().surahName,
            ayahNumber = ayah().numberInSurah,
            backgroundRes = R.drawable.wall_ivory_01,
            quranFontId = "scheherazade"
        )
        val file2 = onTextWallpaper?.let { AyahImageRenderer.save(ctx, it) }
        assertNotNull(file2)
        file2!!.copyTo(File("build/visual/ayah-share-on-text-wallpaper.png"), overwrite = true)
    }

    @Test
    fun share_dialog_shows_the_image_preview_and_backgrounds() {
        composeTestRule.setContent {
            MyApplicationTheme {
                ShareAyahDialog(ayah = ayah(), onDismiss = {})
            }
        }
        composeTestRule.onNodeWithTag("share_ayah_dialog").assertExists()
        composeTestRule.onNodeWithTag("ayah_image_preview").assertExists()
        composeTestRule.onNodeWithTag("share_ayah_image_btn").assertExists()
        composeTestRule.onNodeWithTag("ayah_bg_g:wall_ivory_01").assertExists()
        org.junit.Assert.assertEquals("الـ٣٠ خلفية كلهم في الاختيار", 30, com.example.data.theme.WallpaperGallery.items.size)
        composeTestRule.onNodeWithTag("share_ayah_dialog").captureRoboImage("build/visual/share-ayah-image-360dp.png")
    }
}
