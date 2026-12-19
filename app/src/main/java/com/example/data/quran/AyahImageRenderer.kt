package com.example.data.quran

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.more.FontPrefs
import java.io.File

/**
 * بيرسم الآية على صورة مربّعة جاهزة للمشاركة: نص الآية بخط المصحف، وخلفية من خلفيات
 * التطبيق، وإطار ذهبي، وسطر السورة ورقم الآية.
 * كله نص ورسم هندسي — مفيش أي كائن حي بيترسم جوه الصورة.
 */
object AyahImageRenderer {
    const val SIZE = 1080
    private const val PAD = 96f
    private const val GOLD = 0xFFC9972C.toInt()

    /** خط نص المصحف اللي المستخدم مختاره، ولو «خط النظام» بنستخدم شهرزاد لأنه أقرب لخط المصحف. */
    fun fontRes(quranFontId: String?): Int = when (quranFontId) {
        "amiri" -> R.font.amiri
        "noto_naskh" -> R.font.noto_naskh
        "scheherazade" -> R.font.scheherazade_new
        else -> R.font.scheherazade_new
    }

    private fun typeface(context: Context, quranFontId: String?): Typeface =
        try {
            ResourcesCompat.getFont(context, fontRes(quranFontId)) ?: Typeface.SERIF
        } catch (_: Throwable) {
            Typeface.SERIF
        }

    /** بيرسم الصورة ويرجّعها في الذاكرة (للمعاينة وللمشاركة). */
    fun bitmap(
        context: Context,
        ayahText: String,
        surahName: String,
        ayahNumber: Int,
        backgroundRes: Int,
        quranFontId: String? = FontPrefs.quranFont.value
    ): Bitmap? = try {
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        // البتماب ممكن ييجي بذاكرة مش مصفّرة، فبنمسحه الأول عشان مفيش رسمة قديمة تبان تحتها
        out.eraseColor(Color.parseColor("#0B3B2E"))
        val canvas = Canvas(out)
        drawBackground(context, canvas, backgroundRes)
        drawScrim(canvas)
        drawFrame(canvas)
        drawAyah(context, canvas, ayahText, quranFontId)
        drawFooter(canvas, surahName, ayahNumber)
        out
    } catch (_: Throwable) {
        null
    }

    private fun drawBackground(context: Context, canvas: Canvas, res: Int) {
        canvas.drawColor(Color.parseColor("#0B3B2E"))
        if (res == 0) return
        val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val src = try {
            BitmapFactory.decodeResource(context.resources, res, opts)
        } catch (_: Throwable) {
            null
        } ?: return
        // قصّ في النص (center-crop) عشان الخلفية تملا المربع من غير ما تتشوّه
        val side = minOf(src.width, src.height)
        val left = (src.width - side) / 2
        val top = (src.height - side) / 2
        val crop = Rect(left, top, left + side, top + side)
        // الخلفية بتتصغّر لدرجة صغيرة وبعدين تتكبّر: ده بيعمل تمويه ناعم، فأي خط أو آية
        // مرسومة جوه صورة الخلفية ما تتنافسش مع نص الآية اللي بنكتبه
        val tiny = try {
            val square = Bitmap.createBitmap(src, crop.left, crop.top, side, side)
            val small = Bitmap.createScaledBitmap(square, 40, 40, true)
            square.recycle()
            small
        } catch (_: Throwable) {
            null
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val target = RectF(0f, 0f, SIZE.toFloat(), SIZE.toFloat())
        if (tiny != null) {
            canvas.drawBitmap(tiny, null, target, paint)
            tiny.recycle()
        } else {
            canvas.drawBitmap(src, crop, target, paint)
        }
        src.recycle()
        // طبقة لون التطبيق فوق الخلفية: بتذوّب تفاصيلها وتخلي الألوان هادية ورا النص
        val wash = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B3B2E"); alpha = 120 }
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), wash)
    }

    /** تعتيم متدرّج فوق الخلفية عشان النص يفضل مقروء على أي صورة. */
    private fun drawScrim(canvas: Canvas) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, SIZE.toFloat(),
                intArrayOf(0x40000000, 0x99000000.toInt(), 0x40000000),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), paint)
    }

    private fun drawFrame(canvas: Canvas) {
        val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = GOLD
        }
        val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = GOLD
            alpha = 150
        }
        canvas.drawRoundRect(RectF(36f, 36f, SIZE - 36f, SIZE - 36f), 42f, 42f, outer)
        canvas.drawRoundRect(RectF(56f, 56f, SIZE - 56f, SIZE - 56f), 30f, 30f, inner)
    }

    private fun ayahPaint(context: Context, quranFontId: String?, size: Float): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typeface(context, quranFontId)
            textSize = size
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
        }

    /** يقسّم الآية سطور على عرض المساحة، من غير أي قص لكلمة. */
    private fun wrap(text: String, paint: TextPaint, maxWidth: Float): List<String> {
        val words = text.split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val lines = ArrayList<String>()
        var current = words.first()
        for (i in 1 until words.size) {
            val candidate = current + " " + words[i]
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                lines.add(current)
                current = words[i]
            }
        }
        lines.add(current)
        return lines
    }

    /** يصغّر الخط لحد ما الآية تدخل في المساحة كلها، وبيرجّع السطور والخط النهائي. */
    private fun fit(
        context: Context,
        quranFontId: String?,
        text: String,
        width: Float,
        maxHeight: Float
    ): Pair<List<String>, TextPaint> {
        var size = 84f
        var paint = ayahPaint(context, quranFontId, size)
        var lines = wrap(text, paint, width)
        fun tooWide() = lines.any { paint.measureText(it) > width }
        while (size > 26f && (lines.size * (size * 1.55f) > maxHeight || tooWide())) {
            size -= 3f
            paint = ayahPaint(context, quranFontId, size)
            lines = wrap(text, paint, width)
        }
        return lines to paint
    }

    private fun drawAyah(context: Context, canvas: Canvas, ayahText: String, quranFontId: String?) {
        val width = SIZE - 2 * PAD
        val text = "﴿ $ayahText ﴾"
        val (lines, paint) = fit(context, quranFontId, text, width, SIZE * 0.56f)
        if (lines.isEmpty()) return
        val lineHeight = paint.textSize * 1.55f
        val blockHeight = lineHeight * lines.size
        var y = (SIZE - blockHeight) / 2f - paint.textSize * 0.35f
        // ظل خفيف بسيط: نفس السطر بلون داكن شفاف تحت السطر الأبيض، عشان النص يبان على أي خلفية
        val shadow = TextPaint(paint).apply { color = 0x99000000.toInt() }
        for (line in lines) {
            y += lineHeight
            // لو القياس طلع أقل من الحقيقة، بنضغط السطر نفسه لحد ما يدخل جوه العرض
            val measured = paint.measureText(line)
            paint.textScaleX = if (measured > width) width / measured else 1f
            shadow.textScaleX = paint.textScaleX
            canvas.drawText(line, SIZE / 2f + 2f, y + 3f, shadow)
            canvas.drawText(line, SIZE / 2f, y, paint)
        }
        paint.textScaleX = 1f
    }

    private fun drawFooter(canvas: Canvas, surahName: String, ayahNumber: Int) {
        val gold = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 40f
            color = GOLD
            textAlign = Paint.Align.CENTER
        }
        val line = "سورة $surahName • الآية $ayahNumber"
        canvas.drawText(line, SIZE / 2f, SIZE - 168f, gold)

        val brand = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textSize = 30f
            color = Color.WHITE
            alpha = 165
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("تطبيق ترتيلي", SIZE / 2f, SIZE - 104f, brand)
    }

    /** بيحفظ الصورة في مجلد التطبيق ويرجّع الملف. */
    fun save(context: Context, bmp: Bitmap): File? = try {
        val dir = File(context.filesDir, "share_ayah").apply { mkdirs() }
        val file = File(dir, "ayah-${System.currentTimeMillis()}.png")
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        if (file.length() > 0) file else null
    } catch (_: Throwable) {
        null
    }

    /** Intent حقيقي لمشاركة الصورة عبر أي تطبيق بيستقبل صور (واتساب، تلجرام، غيره). */
    fun share(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "من تطبيق ترتيلي")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
