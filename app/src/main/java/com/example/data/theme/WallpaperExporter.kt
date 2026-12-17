package com.example.data.theme

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.DrawableRes
import java.io.IOException

/**
 * حفظ وتعيين خلفيات المعرض: حفظ في صور الهاتف، أو تعيينها خلفيةً لنظام أندرويد.
 * كل الحاجات من ملفات مدمجة جوه التطبيق — مفيش نت ولا روابط عامة.
 */
object WallpaperExporter {

    private fun load(context: Context, res: Int): Bitmap? = try {
        BitmapFactory.decodeResource(context.resources, res)
    } catch (_: Throwable) {
        null
    }

    /** يحفظ الخلفية في معرض صور الهاتف ويرجّع المسار اللي يظهر للمستخدم. */
    fun saveToPictures(context: Context, @DrawableRes res: Int, name: String): String {
        val bitmap = load(context, res) ?: throw IOException("مقدرتش أقرأ الصورة")
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.jpg")
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Tarteeli")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IOException("مقدرتش أجهّز مكان الصورة")
                var written = 0L
                resolver.openOutputStream(uri, "w")?.use { out ->
                    written = if (bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)) 1L else 0L
                } ?: throw IOException("مقدرتش أكتب الصورة")
                resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
                if (written == 0L) throw IOException("الكتابة فشلت")
                return "Pictures/Tarteeli/$name.jpg"
            }
            @Suppress("DEPRECATION")
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val out = java.io.File(dir, "$name.jpg")
            out.parentFile?.mkdirs()
            out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
            return out.absolutePath
        } finally {
            bitmap.recycle()
        }
    }

    /** يعيّن الخلفية كخلفية شاشة الموبايل نفسها. */
    fun setAsDeviceWallpaper(context: Context, @DrawableRes res: Int): Boolean {
        val bitmap = load(context, res) ?: return false
        return try {
            val manager = WallpaperManager.getInstance(context)
            manager.setBitmap(bitmap)
            true
        } catch (_: Exception) {
            false
        } finally {
            bitmap.recycle()
        }
    }
}
