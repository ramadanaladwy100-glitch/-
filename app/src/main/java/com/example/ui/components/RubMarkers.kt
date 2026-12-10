package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.quran.QuranRub
import kotlinx.coroutines.delay

/**
 * تنبيه بيظهر ثانية تقريبًا أول ما تقلب على صفحة بتبدأ ربع حزب أو حزب أو جزء،
 * وبعدها يختفي لوحده عشان مايشغلش القراية.
 */
@Composable
fun RubBoundaryBanner(
    page: Int,
    modifier: Modifier = Modifier,
    forceShow: Boolean = false,
    millis: Long = 1300L
) {
    val mark = remember(page) { QuranRub.markAtPage(page) }
    var visible by remember { mutableStateOf(forceShow && mark != null) }
    var shown by remember { mutableStateOf(if (forceShow) mark else null) }

    LaunchedEffect(page, forceShow) {
        if (mark == null) {
            visible = false
            shown = null
            return@LaunchedEffect
        }
        shown = mark
        visible = true
        if (!forceShow) {
            delay(millis)
            visible = false
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it / 4 },
        exit = fadeOut(),
        modifier = modifier
    ) {
        val m = shown ?: mark ?: return@AnimatedVisibility
        Surface(
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.95f),
            contentColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            shadowElevation = 8.dp,
            modifier = Modifier.testTag("rub_banner")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = m.label,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = m.note,
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * شريط رفيع في جنب صفحة المصحف زي المطبوع: الحزب الحالي، وتحته الربع.
 * بيتحط على الحرف الشمال من الصفحة.
 */
@Composable
fun MushafMarginRail(
    page: Int,
    modifier: Modifier = Modifier,
    bookmarked: Boolean = false,
    color: Color = Color(0xFF1F7A4D)
) {
    // زي المطبوع: الشريط بيقول الحزب الحالي، ولو الصفحة بداية ربع بيقول اسم الربع
    val label = remember(page) {
        QuranRub.markAtPage(page)?.label ?: ("الحزب " + QuranRub.ar(QuranRub.hizbAtPage(page)))
    }
    val ribbon = if (bookmarked) Color(0xFFC9A227) else color
    Column(
        modifier = modifier
            .width(26.dp)
            .background(ribbon.copy(alpha = if (bookmarked) 0.18f else 0.10f), RoundedCornerShape(8.dp))
            .testTag("mushaf_margin_rail"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // شريط العلامة: بيظهر في جنب الصفحة اللي فيها علامة
        if (bookmarked) {
            Icon(
                imageVector = Icons.Default.Bookmark,
                contentDescription = "صفحة عليها علامة",
                tint = Color(0xFFC9A227),
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(16.dp)
                    .testTag("mushaf_bookmark_ribbon")
            )
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            // بنقيس النص على طوله الطبيعي الأول وبعدين نلفّه، عشان مايتقصّش على عرض الشريط
            Text(
                text = label,
                color = ribbon,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .wrapContentSize(Alignment.Center, unbounded = true)
                    .rotate(-90f)
                    .testTag("mushaf_margin_label")
            )
        }
    }
}
