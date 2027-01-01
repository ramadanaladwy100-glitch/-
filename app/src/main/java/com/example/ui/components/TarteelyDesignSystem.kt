package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppTheme
import com.example.ui.theme.THEME_TARTEELY
import com.example.ui.theme.TarteelyDisplayFont
import com.example.ui.theme.TarteelySerifFont
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun isTarteelyTheme(): Boolean = LocalAppTheme.current.id == THEME_TARTEELY

/**
 * خلفية ترتيلي الأصلية:
 * لمسات هندسية إسلامية ناعمة (مثمن ونجوم هندسية متداخلة دون أي صور لذوات الأرواح)
 * بألوان الزمردي العميق والذهبي العتيق والكريمي الدافئ، مع تكيف كامل مع الوضع الليلي.
 */
@Composable
fun TarteelyGeometricBackdrop(modifier: Modifier = Modifier) {
    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val isDark = bg.red < 0.25f

    Box(modifier = modifier.fillMaxSize().background(bg)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft diagonal emerald & cream ambient wash
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        primary.copy(alpha = if (isDark) 0.16f else 0.06f),
                        Color.Transparent,
                        gold.copy(alpha = if (isDark) 0.07f else 0.05f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )

            // Whisper top-start gold medallion glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        gold.copy(alpha = if (isDark) 0.10f else 0.065f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.85f, h * 0.08f),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.85f, h * 0.08f)
            )

            // Original interlocking 8-point rosette lattice in opposite corners
            val lineColor = if (isDark) gold.copy(alpha = 0.07f) else primary.copy(alpha = 0.05f)
            val stroke = Stroke(width = 1.dp.toPx())
            drawTarteelyRosette(Offset(w * 0.96f, h * 0.10f), w * 0.24f, lineColor, stroke)
            drawTarteelyRosette(Offset(w * 0.04f, h * 0.88f), w * 0.26f, lineColor, stroke)

            // Delicate top architectural arch line
            val arch = Path().apply {
                moveTo(0f, 40.dp.toPx())
                quadraticTo(w * 0.5f, -6.dp.toPx(), w, 40.dp.toPx())
            }
            drawPath(
                path = arch,
                color = gold.copy(alpha = if (isDark) 0.16f else 0.14f),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTarteelyRosette(
    center: Offset,
    radius: Float,
    color: Color,
    stroke: Stroke
) {
    // Two rotated squares forming an authentic Islamic Rub el Hizb octagram
    for (rotDeg in listOf(0.0, 45.0)) {
        val path = Path()
        for (i in 0 until 4) {
            val angle = (rotDeg + i * 90.0) * PI / 180.0
            val x = center.x + (radius * cos(angle)).toFloat()
            val y = center.y + (radius * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = color, style = stroke)
    }
    drawCircle(color = color, radius = radius * 0.72f, center = center, style = stroke)
    drawCircle(color = color, radius = radius * 0.36f, center = center, style = stroke)
}

/**
 * شريط ترتيلي العلوي الموحّد لجميع الأقسام الرئيسية والفرعية:
 * متوازن بصريًا مع خط ذهبي رفيع وأزرار رجوع وبحث ومفضلة بأبعاد لمس >= 48dp.
 */
@Composable
fun TarteelyTopHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    onFavorites: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val isDark = bg.red < 0.25f
    val headerBg = if (isDark) Color(0xFF0D211B) else Color(0xFF0B5B45)
    val textColor = Color(0xFFFFFBF2)

    Surface(
        color = headerBg,
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle geometric diamond ornament at bottom-end edge
            Canvas(modifier = Modifier.matchParentSize()) {
                val stroke = Stroke(width = 1.dp.toPx())
                drawTarteelyRosette(
                    center = Offset(size.width * 0.08f, size.height * 0.5f),
                    radius = size.height * 0.55f,
                    color = gold.copy(alpha = 0.14f),
                    stroke = stroke
                )
                drawLine(
                    color = gold.copy(alpha = 0.55f),
                    start = Offset(24.dp.toPx(), size.height - 1.dp.toPx()),
                    end = Offset(size.width - 24.dp.toPx(), size.height - 1.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("tarteely_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = textColor
                        )
                    }
                } else {
                    Spacer(Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                    Text(
                        text = title,
                        fontFamily = TarteelySerifFont,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = gold.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onSearch != null) {
                    IconButton(
                        onClick = onSearch,
                        modifier = Modifier.testTag("tarteely_header_search")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "بحث", tint = textColor)
                    }
                }
                if (onFavorites != null) {
                    IconButton(
                        onClick = onFavorites,
                        modifier = Modifier.testTag("tarteely_header_favorites")
                    ) {
                        Icon(Icons.Default.Bookmarks, contentDescription = "المفضلة", tint = gold)
                    }
                }
                actions()
            }
        }
    }
}

/**
 * نموذج عنصر بطاقة داخل شاشات الأقسام الرئيسية والفرعية.
 */
data class TarteelyHubItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badge: String? = null,
    val accent: Color? = null,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * بطاقة قسم مستقل في ترتيلي:
 * واضحة، متسقة، سريعة التصفح، بدون تكدس أو تمرير طويل.
 */
@Composable
fun TarteelyHubCard(
    item: TarteelyHubItem,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val accent = item.accent ?: primary
    val bg = MaterialTheme.colorScheme.surface
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f

    Surface(
        onClick = item.onClick,
        shape = RoundedCornerShape(20.dp),
        color = bg,
        border = BorderStroke(
            width = 0.9.dp,
            color = if (isDark) gold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = if (isDark) 0.dp else 2.dp,
        modifier = modifier
            .heightIn(min = if (compact) 112.dp else 128.dp)
            .testTag(item.testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = if (isDark) 0.20f else 0.12f))
                        .border(0.8.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = if (isDark && accent == primary) MaterialTheme.colorScheme.primary else accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (!item.badge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = gold.copy(alpha = if (isDark) 0.20f else 0.16f)
                    ) {
                        Text(
                            text = item.badge,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) gold else Color(0xFF7A5A12),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * صف أفقي أنيق للبطاقات العريضة (مثل الكتب أو الأقسام الفرعية المميزة).
 */
@Composable
fun TarteelyListCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badge: String? = null,
    accent: Color? = null,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val tone = accent ?: primary
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            0.9.dp,
            if (isDark) gold.copy(alpha = 0.20f) else MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = if (isDark) 0.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tone.copy(alpha = if (isDark) 0.20f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tone, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!badge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = gold.copy(alpha = if (isDark) 0.22f else 0.16f)
                ) {
                    Text(
                        text = badge,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) gold else Color(0xFF7A5A12),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.ChevronLeft,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * شبكة 2 أعمدة نظيفة للأقسام الرئيسية والفرعية.
 */
@Composable
fun TarteelyHubGrid(
    items: List<TarteelyHubItem>,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { item ->
                    TarteelyHubCard(
                        item = item,
                        compact = compact,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * عنوان قسم صغير مع معيّن ذهبي أصيل.
 */
@Composable
fun TarteelySectionLabel(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null
) {
    val gold = MaterialTheme.colorScheme.secondary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(gold)
            )
            Text(
                text = title,
                fontFamily = TarteelyDisplayFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                // نفس سبب عنوان الرئيسية: الـprimary على خلفية غامقة تباينه ضعيف
                color = if (MaterialTheme.colorScheme.background.red < 0.25f) gold
                        else MaterialTheme.colorScheme.primary
            )
        }
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * شريط تمهيدي مدمج لشاشة كل قسم رئيسي (أنيق وصغير الارتفاع حتى تظهر البطاقات فوراً بدون تمرير).
 */
@Composable
fun TarteelyCompactBanner(
    title: String,
    subtitle: String,
    badge: String? = null,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, gold.copy(alpha = if (isDark) 0.35f else 0.40f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        if (isDark) listOf(Color(0xFF0E3328), Color(0xFF154737))
                        else listOf(Color(0xFF0B5B45), Color(0xFF16785D))
                    )
                )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawTarteelyRosette(
                    center = Offset(size.width * 0.08f, size.height * 0.5f),
                    radius = size.height * 0.7f,
                    color = gold.copy(alpha = 0.14f),
                    stroke = Stroke(width = 1.dp.toPx())
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(gold.copy(alpha = 0.20f))
                        .border(0.8.dp, gold.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = gold, modifier = Modifier.size(24.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        fontFamily = TarteelySerifFont,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFFBF2)
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.5.sp,
                        color = Color(0xFFE7EFEA).copy(alpha = 0.90f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!badge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = gold.copy(alpha = 0.24f),
                        border = BorderStroke(0.6.dp, gold.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = badge,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFF3CC),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
