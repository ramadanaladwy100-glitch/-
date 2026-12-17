package com.example.data.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.DrawableRes
import com.example.R
import java.io.File

/** الشاشات اللي ليها خلفية. شاشة قراءة المصحف نفسها مش منهم: الورق بيفضل فاتح ونضيف. */
enum class WallpaperScreen(val key: String, val title: String) {
    HOME("home", "الرئيسية"),
    PRAYER("prayer", "مواقيت الصلاة والأذان"),
    AZKAR("azkar", "الأذكار والتسبيح"),
    QIBLA("qibla", "القبلة"),
    QURAN_INDEX("quran_index", "فهرس المصحف والعلامات")
}

data class WallpaperOption(val id: String, val title: String, @DrawableRes val res: Int)

/**
 * خلفيات الشاشات: اختيار لكل شاشة، مع إمكانية إضافة صورة من جهاز المستخدم.
 * كل حاجة محفوظة محليًا في SharedPreferences + مجلد التطبيق، ومافيش أي شبكة.
 */
object WallpaperStore {
    const val DEFAULT_ID = "default"
    const val CUSTOM_ID = "custom"
    private const val PREFS = "tarteeli_wallpapers"

    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    val builtInOptions = listOf(
        WallpaperOption(DEFAULT_ID, "بدون خلفية", 0),
        WallpaperOption("madinah", "مسجد المدينة ليلًا", R.drawable.bg_madinah),
        WallpaperOption("mushaf", "مصحف على حامل", R.drawable.bg_mushaf),
        WallpaperOption("kaaba", "الكعبة", R.drawable.bg_kaaba),
        WallpaperOption("lanterns", "زخرفة وفوانيس", R.drawable.bg_lanterns)
    )

    fun selectedId(c: Context, screen: WallpaperScreen): String =
        p(c).getString("screen_${screen.key}", DEFAULT_ID) ?: DEFAULT_ID

    fun setSelected(c: Context, screen: WallpaperScreen, id: String) {
        p(c).edit().putString("screen_${screen.key}", id).apply()
    }

    /** يرجع الشاشة للافتراضي ويمسح الصورة المخصصة بتاعتها. */
    fun reset(c: Context, screen: WallpaperScreen) {
        p(c).edit().remove("screen_${screen.key}").apply()
        customFile(c, screen).delete()
    }

    fun customFile(c: Context, screen: WallpaperScreen): File =
        File(File(c.filesDir, "wallpapers"), "${screen.key}.jpg")

    fun hasCustom(c: Context, screen: WallpaperScreen): Boolean = customFile(c, screen).let { it.isFile && it.length() > 0 }

    /** كل الخيارات المتاحة للشاشة: الجاهزة + صورة الجهاز لو موجودة. */
    fun optionsFor(c: Context, screen: WallpaperScreen): List<WallpaperOption> =
        if (hasCustom(c, screen)) builtInOptions + WallpaperOption(CUSTOM_ID, "صورتك من الجهاز", 0)
        else builtInOptions

    /**
     * ينسخ صورة من معرض المستخدم للشاشة المطلوبة.
     * بيصغّرها (أطول ضلع 1600 بكسل) ويضغطها JPEG عشان ما تبطّأش التطبيق.
     */
    fun importCustom(c: Context, screen: WallpaperScreen, uri: Uri): Boolean {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
            val sample = maxOf(1, maxOf(bounds.outWidth, bounds.outHeight) / 1600)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = Integer.highestOneBit(sample)
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bitmap = c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return false
            val scaled = scaleDown(bitmap, 1600)
            val dir = File(c.filesDir, "wallpapers").apply { mkdirs() }
            val out = File(dir, "${screen.key}.jpg")
            out.outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, 82, it) }
            if (scaled !== bitmap) scaled.recycle()
            bitmap.recycle()
            setSelected(c, screen, CUSTOM_ID)
            out.length() > 0
        } catch (_: Exception) {
            false
        } catch (_: OutOfMemoryError) {
            false
        }
    }

    private fun scaleDown(bitmap: Bitmap, maxSide: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = maxOf(w, h)
        if (longest <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }

    /** صورة الخلفية الجاهزة للشاشة، أو null لو مفيش خلفية. */
    @DrawableRes
    fun resFor(c: Context, screen: WallpaperScreen): Int {
        val id = selectedId(c, screen)
        if (id == CUSTOM_ID) return 0
        if (id.startsWith("g:")) return WallpaperGallery.find(id)?.res ?: 0
        return builtInOptions.firstOrNull { it.id == id }?.res ?: 0
    }

    fun customBitmap(c: Context, screen: WallpaperScreen): Bitmap? {
        if (selectedId(c, screen) != CUSTOM_ID) return null
        val f = customFile(c, screen)
        if (!f.isFile) return null
        return try {
            BitmapFactory.decodeFile(f.absolutePath)
        } catch (_: Throwable) {
            null
        }
    }

    /** نسبة التعتيم فوق الصورة: أعلى في الوضع الليلي عشان النص يفضل واضح. */
    fun scrimFor(darkTheme: Boolean): Float = if (darkTheme) 0.78f else 0.55f
}
