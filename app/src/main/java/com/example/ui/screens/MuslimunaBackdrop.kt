package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppTheme
import com.example.ui.theme.THEME_MUSLIMUNA
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun isMuslimunaTheme(): Boolean = LocalAppTheme.current.id == THEME_MUSLIMUNA

/**
 * خلفية داخلية هادئة ومميزة بهوية «أنا مسلم ومسلمونا»:
 * تدرج زمردي/لؤلؤي خفيف مع هالة ذهبية ناعمة وزخرفة هندسية إسلامية رقيقة
 * تتكيف تلقائيًا مع الوضع الفاتح والداكن دون تشويش على النصوص.
 */
@Composable
fun MuslimunaBackdrop(modifier: Modifier = Modifier) {
    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val isDark = bg.red < 0.25f

    Box(modifier = modifier.fillMaxSize().background(bg)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft top emerald twilight wash
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primary.copy(alpha = if (isDark) 0.20f else 0.08f),
                        Color.Transparent,
                        gold.copy(alpha = if (isDark) 0.06f else 0.04f)
                    )
                )
            )

            // Whisper radial golden halo in top corner
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        gold.copy(alpha = if (isDark) 0.12f else 0.07f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.12f, h * 0.08f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.12f, h * 0.08f)
            )

            // Subtle Islamic 8-point geometric star emblems in corners
            val strokeColor = if (isDark) gold.copy(alpha = 0.065f) else primary.copy(alpha = 0.055f)
            val stroke = Stroke(width = 1.2.dp.toPx())
            drawIslamicStar(
                center = Offset(w * 0.92f, h * 0.14f),
                outerRadius = w * 0.22f,
                innerRadius = w * 0.105f,
                color = strokeColor,
                stroke = stroke
            )
            drawIslamicStar(
                center = Offset(w * 0.08f, h * 0.86f),
                outerRadius = w * 0.24f,
                innerRadius = w * 0.115f,
                color = strokeColor,
                stroke = stroke
            )

            // Fine arched hairline framing the top
            val archPath = Path().apply {
                moveTo(0f, h * 0.06f)
                quadraticTo(w * 0.5f, h * 0.0f, w, h * 0.06f)
            }
            drawPath(archPath, color = gold.copy(alpha = if (isDark) 0.12f else 0.10f), style = Stroke(1.dp.toPx()))
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawIslamicStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color,
    stroke: Stroke
) {
    val points = 16
    val path = Path()
    for (i in 0 until points) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = (i * 2.0 * PI / points) - PI / 2.0
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color, style = stroke)
    drawCircle(color = color, radius = innerRadius * 0.62f, center = center, style = stroke)
}

/**
 * شريط علوي موحد للشاشات الداخلية بهوية «أنا مسلم ومسلمونا»
 * (تدرج زمردي داكن أنيق + خط ذهبي ناعم أسفل الرأس + حواف سفلية دائرية).
 */
@Composable
fun MuslimunaInternalTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    includeStatusBars: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f
    val startColor = if (isDark) Color(0xFF0A322C) else Color(0xFF09423B)
    val endColor = if (isDark) Color(0xFF0F4C44) else Color(0xFF0F6B5F)
    val gold = Color(0xFFE8C670)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(Brush.horizontalGradient(listOf(startColor, endColor)))
    ) {
        // Subtle geometric glow inside the header
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(gold.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.35f),
                    radius = size.maxDimension * 0.45f
                ),
                radius = size.maxDimension * 0.45f,
                center = Offset(size.width * 0.15f, size.height * 0.35f)
            )
            // Golden bottom hairline
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, gold.copy(alpha = 0.65f), Color.Transparent)
                ),
                start = Offset(24.dp.toPx(), size.height - 1.dp.toPx()),
                end = Offset(size.width - 24.dp.toPx(), size.height - 1.dp.toPx()),
                strokeWidth = 1.2.dp.toPx()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (includeStatusBars) Modifier.statusBarsPadding() else Modifier)
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        tint = Color(0xFFFFFDF7)
                    )
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color(0xFFFFFDF7),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = gold.copy(alpha = 0.9f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
    }
}
