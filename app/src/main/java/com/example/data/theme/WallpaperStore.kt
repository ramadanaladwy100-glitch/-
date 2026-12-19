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

    private val lumCache = HashMap<String, Double>()

    /**
     * هل الخلفية المختارة للشاشة دي فاتحة؟
     * بنقرا صورة الخلفية نفسها (الجاهزة أو صورة المستخدم) ونحسب متوسط السطوع،
     * عشان أسماء الأيقونات تختار لونها من اللي وراها فعلاً مش من لون ثابت في الكود.
     */
    fun isLightBackground(c: Context, screen: WallpaperScreen): Boolean =
        luminance(c, screen) > 0.58

    /** متوسط سطوع الخلفية من ٠ لـ١ (٠ = غامقة جدًا، ١ = بيضاء). */
    fun luminance(c: Context, screen: WallpaperScreen): Double {
        val id = selectedId(c, screen)
        if (id == DEFAULT_ID) return 0.0
        val key = screen.key + "|" + id
        lumCache[key]?.let { return it }
        val value = try {
            val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
            val bmp = if (id == CUSTOM_ID) {
                customBitmap(c, screen)
            } else {
                val res = resFor(c, screen)
                if (res == 0) null else BitmapFactory.decodeResource(c.resources, res, opts)
            }
            if (bmp == null) 0.0 else averageLuminance(bmp).also { if (id != CUSTOM_ID) bmp.recycle() }
        } catch (_: Throwable) {
            0.0
        }
        lumCache[key] = value
        return value
    }

    private fun averageLuminance(bmp: Bitmap): Double {
        var sum = 0.0
        var count = 0
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                val px = bmp.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                sum += (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0
                count++
                x += 6
            }
            y += 6
        }
        if (count == 0) return 0.0
        return sum / count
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
