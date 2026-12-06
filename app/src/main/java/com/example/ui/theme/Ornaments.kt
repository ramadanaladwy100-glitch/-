package com.example.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme

/** فاصل بشكل طغراء مبسّط: خطان وزخرفة معينات في الوسط. بيظهر في الثيم العثماني بس. */
@Composable
fun TughraDivider(modifier: Modifier = Modifier) {
    if (!LocalAppTheme.current.ornate) return
    val gold = MaterialTheme.colorScheme.secondary
    val main = MaterialTheme.colorScheme.primary
    Canvas(modifier.fillMaxWidth().height(18.dp)) {
        val cy = size.height / 2f
        val cx = size.width / 2f
        val gap = 34.dp.toPx()
        drawLine(gold, Offset(0f, cy), Offset(cx - gap, cy), strokeWidth = 1.5.dp.toPx())
        drawLine(gold, Offset(cx + gap, cy), Offset(size.width, cy), strokeWidth = 1.5.dp.toPx())
        // معين كبير في النص وعلى جنبيه معينان صغيران
        fun diamond(x: Float, r: Float, color: Color, fill: Boolean) {
            val p = Path().apply {
                moveTo(x, cy - r); lineTo(x + r, cy); lineTo(x, cy + r); lineTo(x - r, cy); close()
            }
            if (fill) drawPath(p, color) else drawPath(p, color, style = Stroke(1.5.dp.toPx()))
        }
        diamond(cx, 7.dp.toPx(), main, true)
        diamond(cx, 11.dp.toPx(), gold, false)
        diamond(cx - 22.dp.toPx(), 4.dp.toPx(), gold, true)
        diamond(cx + 22.dp.toPx(), 4.dp.toPx(), gold, true)
    }
}

/** زوايا أرابيسك: قوس مزدوج في كل ركن. بيظهر في الثيم العثماني بس. */
@Composable
fun Modifier.arabesqueCorners(): Modifier {
    if (!LocalAppTheme.current.ornate) return this
    val gold = MaterialTheme.colorScheme.secondary
    return this.drawBehind {
        val r = 14.dp.toPx()
        val w = 1.6.dp.toPx()
        val m = 4.dp.toPx()
        fun corner(x: Float, y: Float, sx: Float, sy: Float) {
            for (k in 0..1) {
                val rr = r - k * 5.dp.toPx()
                val left = if (sx > 0) x else x - rr * 2
                val top = if (sy > 0) y else y - rr * 2
                drawArc(gold, startAngle = when { sx > 0 && sy > 0 -> 180f; sx < 0 && sy > 0 -> 270f; sx < 0 -> 0f; else -> 90f },
                    sweepAngle = 90f, useCenter = false, topLeft = Offset(left, top), size = Size(rr * 2, rr * 2), style = Stroke(w))
            }
        }
        corner(m, m, 1f, 1f); corner(size.width - m, m, -1f, 1f)
        corner(m, size.height - m, 1f, -1f); corner(size.width - m, size.height - m, -1f, -1f)
    }
}
