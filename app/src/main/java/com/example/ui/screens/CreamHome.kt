package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CreamMint
import com.example.ui.theme.CreamTeal

/**
 * خلفية التصميم الفاتح الجديد: تدرّج منت فاتح، وزخرفة جامع مرسومة بالكود
 * (قباب ومآذن وأقواس خطية) — مفيش أي صور، ولا ذوات أرواح.
 */
@Composable
fun CreamBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CreamMint, Color(0xFFFDFCF8), Color(0xFFFFFFFF))))
    ) {
        Canvas(Modifier.fillMaxWidth().height(210.dp)) {
            drawMosqueOrnament(
                color = CreamTeal.copy(alpha = 0.16f),
                width = size.width,
                height = size.height
            )
        }
    }
}

/** رسم زخرفي: ثلاث قباب، مآذن، وأقواس — خطوط رفيعة بلون التركواز */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMosqueOrnament(
    color: Color,
    width: Float,
    height: Float
) {
    val baseY = height * 0.86f
    val stroke = Stroke(width = 1.6.dp.toPx())
    val centerX = width / 2f

    // الأرضية
    drawLine(color.copy(alpha = 0.7f), Offset(width * 0.06f, baseY), Offset(width * 0.94f, baseY), strokeWidth = 1.2.dp.toPx())

    // القبة الوسطى
    val bigDome = Path().apply {
        moveTo(centerX - width * 0.20f, baseY)
        lineTo(centerX - width * 0.20f, baseY - height * 0.20f)
        cubicTo(
            centerX - width * 0.20f, baseY - height * 0.52f,
            centerX + width * 0.20f, baseY - height * 0.52f,
            centerX + width * 0.20f, baseY - height * 0.20f
        )
        lineTo(centerX + width * 0.20f, baseY)
    }
    drawPath(bigDome, color, style = stroke)
    // هلال صغير فوق القبة
    drawCircle(color, radius = 5.dp.toPx(), center = Offset(centerX, baseY - height * 0.56f), style = stroke)

    // قبتان جانبيتان
    listOf(-1f, 1f).forEach { side ->
        val cx = centerX + side * width * 0.31f
        val r = width * 0.10f
        val dome = Path().apply {
            moveTo(cx - r, baseY)
            lineTo(cx - r, baseY - height * 0.12f)
            cubicTo(cx - r, baseY - height * 0.30f, cx + r, baseY - height * 0.30f, cx + r, baseY - height * 0.12f)
            lineTo(cx + r, baseY)
        }
        drawPath(dome, color, style = stroke)
        // مأذنة
        val minaretX = cx + side * width * 0.13f
        drawLine(color, Offset(minaretX, baseY), Offset(minaretX, baseY - height * 0.46f), strokeWidth = 1.2.dp.toPx())
        drawCircle(color, radius = 3.5.dp.toPx(), center = Offset(minaretX, baseY - height * 0.48f), style = stroke)
    }

    // أقواس صغيرة على الأرضية
    for (i in 0..5) {
        val x = width * (0.10f + i * 0.16f)
        val arch = Path().apply {
            moveTo(x - 14.dp.toPx(), baseY)
            lineTo(x - 14.dp.toPx(), baseY - 12.dp.toPx())
            quadraticBezierTo(x, baseY - 34.dp.toPx(), x + 14.dp.toPx(), baseY - 12.dp.toPx())
            lineTo(x + 14.dp.toPx(), baseY)
        }
        drawPath(arch, color.copy(alpha = 0.55f), style = Stroke(width = 1.dp.toPx()))
    }
}

/**
 * رأس الشاشة الرئيسية بالتصميم الجديد: عنوان كبير، سطر تحته بلون التركواز،
 * سطر فرعي رمادي، وزر الوضع الليلي — بمساحات واسعة زي المرجع.
 */
@Composable
fun CreamHomeHeader(
    greeting: String,
    subtitle: String,
    isDark: Boolean,
    onToggleDark: () -> Unit,
    modifier: Modifier = Modifier,
    /** الوضع الأفقي القصير: عنوان سطر واحد صغير من غير سطر توضيحي */
    compact: Boolean = false
) {
    Column(modifier = modifier.fillMaxWidth().testTag("cream_home_header")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = greeting,
                    fontSize = if (compact) 20.sp else 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF17201F),
                    lineHeight = if (compact) 24.sp else 38.sp
                )
                if (!compact) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = CreamTeal
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 3.dp,
                modifier = Modifier.size(if (compact) 38.dp else 46.dp)
            ) {
                IconButton(onClick = onToggleDark, modifier = Modifier.testTag("cream_dark_toggle")) {
                    Icon(
                        imageVector = if (isDark) Icons.Default.WbSunny else Icons.Default.DarkMode,
                        contentDescription = if (isDark) "الوضع النهاري" else "الوضع الليلي",
                        tint = CreamTeal,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/** سطر صغير رمادي تحت العنوان (زي «اكتشف أخطاءك أثناء التلاوة» في المرجع) */
@Composable
fun CreamSubLine(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = 13.sp,
        color = Color(0xFF6C7A78),
        modifier = modifier.fillMaxWidth()
    )
}

/** كارت أبيض بحواف كبيرة وظل خفيف — أساس التصميم الجديد */
@Composable
fun CreamCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = Color.White,
        shadowElevation = 3.dp
    ) {
        Box(Modifier.padding(18.dp)) { content() }
    }
}

/** شريحة صغيرة (chip) بلون منت فاتح — زي شرائح المرجع */
@Composable
fun CreamChip(text: String, modifier: Modifier = Modifier, selected: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) CreamTeal else Color(0xFFE8F2F0),
        modifier = modifier
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else CreamTeal,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

/**
 * نمط عنوان الشاشة: في ثيم «فاتح عصري» عنوان كبير عريض، وفي باقي الثيمات زي ما كان.
 * بيستخدمه عنوان كل شاشة عشان الشكل القديم يفضل زي ما هو.
 */
@Composable
fun creamTitleStyle(): androidx.compose.ui.text.TextStyle {
    val cream = com.example.ui.theme.LocalAppTheme.current.id == com.example.ui.theme.THEME_CREAM
    return if (cream) {
        MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
    } else {
        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
    }
}

/** حجم عنوان الشاشة: ٢٢sp في التصميم الفاتح، والقيمة القديمة في باقي الثيمات */
@Composable
fun creamTitleSize(normal: androidx.compose.ui.unit.TextUnit = 18.sp): androidx.compose.ui.unit.TextUnit {
    val cream = com.example.ui.theme.LocalAppTheme.current.id == com.example.ui.theme.THEME_CREAM
    return if (cream) 22.sp else normal
}
