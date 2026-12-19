package com.example.data.more

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

/** حواف دائرية لصورة الويدجت: الرسم كله جوه مستطيل بحواف ناعمة، والزوايا بره شفافة. */
object WidgetRound {
    fun corners(src: Bitmap, radiusPx: Float): Bitmap {
        if (radiusPx <= 0f) return src
        return try {
            val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
            val c = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val r = RectF(0f, 0f, src.width.toFloat(), src.height.toFloat())
            c.save()
            c.clipRect(r)
            val path = android.graphics.Path().apply { addRoundRect(r, radiusPx, radiusPx, android.graphics.Path.Direction.CW) }
            c.clipPath(path)
            c.drawBitmap(src, 0f, 0f, paint)
            c.restore()
            if (out !== src) src.recycle()
            out
        } catch (_: Throwable) {
            src
        }
    }
}
