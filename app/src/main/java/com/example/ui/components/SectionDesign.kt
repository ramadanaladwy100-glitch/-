package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * بطاقة رأس قسم عصرية راقية بهوية إسلامية هادئة (بدون زخرفة مبالغ فيها أو صور ذوات أرواح).
 * تُمنح كل شاشة داخلية لوحة ألوان مميزة تتناغم مع وظيفتها داخل هوية ترتيلي الموحدة.
 */
@Composable
fun SectionIdentityHero(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradientStart: Color,
    gradientEnd: Color,
    accent: Color,
    modifier: Modifier = Modifier,
    badge: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val isMuslimuna = com.example.ui.theme.LocalAppTheme.current.id == com.example.ui.theme.THEME_MUSLIMUNA
    val heroAccent = if (isMuslimuna) Color(0xFFE8C670) else accent
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (isMuslimuna) 24.dp else 22.dp))
            .background(
                if (isMuslimuna) {
                    Brush.linearGradient(listOf(Color(0xFF083D36), Color(0xFF0F695E)))
                } else {
                    Brush.linearGradient(listOf(gradientStart, gradientEnd))
                }
            )
            .drawBehind {
                // Soft architectural glow orb in top-start (subtle Islamic ambience, zero clutter)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(heroAccent.copy(alpha = if (isMuslimuna) 0.24f else 0.20f), Color.Transparent),
                        center = Offset(size.width * 0.14f, size.height * 0.22f),
                        radius = size.maxDimension * 0.45f
                    ),
                    radius = size.maxDimension * 0.45f,
                    center = Offset(size.width * 0.14f, size.height * 0.22f)
                )
            }
            .border(1.dp, heroAccent.copy(alpha = if (isMuslimuna) 0.48f else 0.38f), RoundedCornerShape(if (isMuslimuna) 24.dp else 22.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(heroAccent.copy(alpha = 0.18f))
                    .border(1.dp, heroAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = heroAccent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        color = Color(0xFFFFFDF6),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!badge.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = heroAccent.copy(alpha = 0.22f),
                            border = BorderStroke(0.6.dp, heroAccent.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = badge,
                                color = heroAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    color = Color(0xFFE6ECE7).copy(alpha = 0.88f),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailing != null) {
                trailing()
            }
        }
    }
}

/**
 * شارة معلومة مختصرة واضحة عالية التباين في الوضعين الفاتح والداكن.
 */
@Composable
fun SectionMetaBadge(
    text: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(0.6.dp, accent.copy(alpha = 0.30f))
    ) {
        Text(
            text = text,
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * زر حالة فارغة أنيق بدل النص المجرّد.
 */
@Composable
fun SectionEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        }
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 18.sp
        )
    }
}
