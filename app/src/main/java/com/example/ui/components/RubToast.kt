package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.quran.QuranRub
import kotlinx.coroutines.delay

/**
 * مربع أسود صغير بيظهر ثانية عند أول ما القراية توصل لبداية ربع أو حزب أو جزء.
 * الربع مرسوم ككسر حقيقي (بسط فوق، خط، مقام تحت) وجنبه اسم الربع بنفس لفظ الشريط
 * اللي تحت الصفحة (QuranRub.quarterNameAtPage). الأرقام إنجليزي.
 */
@Composable
fun RubBoundaryToast(
    page: Int,
    modifier: Modifier = Modifier,
    forceShow: Boolean = false,
    millis: Long = 1100L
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
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        val m = shown ?: mark ?: return@AnimatedVisibility
        val pos = (m.quarter - 1) % 4 // 0 = بداية حزب، 1 ربع، 2 نصف، 3 ثلاثة أرباع
        val juzStart = pos == 0 && m.hizb % 2 == 1
        val fraction = quarterFraction(pos)
        val quarterName = remember(page) { QuranRub.quarterNameAtPage(page) }

        Row(
            modifier = Modifier
                .background(Color.Black, RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("rub_toast"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (fraction != null) {
                FractionBadge(numerator = fraction.first, denominator = fraction.second)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (juzStart) "الجزء ${m.juz}" else quarterName,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                if (juzStart) {
                    Text(
                        text = "الحزب ${m.hizb}",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

/**
 * كسر الربع بأبسط صورة زي المطبوع: الربع 1/4، النص 1/2، التلات أرباع 3/4.
 * بداية الحزب/الجزء من غير كسر (null).
 */
internal fun quarterFraction(pos: Int): Pair<Int, Int>? = when (pos) {
    1 -> 1 to 4
    2 -> 1 to 2
    3 -> 3 to 4
    else -> null
}

/** كسر حقيقي: البسط فوق الخط والمقام تحته. */
@Composable
private fun FractionBadge(numerator: Int, denominator: Int) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.testTag("rub_fraction")
    ) {
        Text(
            text = "$numerator",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 16.sp
        )
        Box(
            modifier = Modifier
                .padding(vertical = 2.dp)
                .width(18.dp)
                .height(1.5.dp)
                .background(Color.White)
        )
        Text(
            text = "$denominator",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 16.sp
        )
    }
}

/** شريط علامة صغير في ركن الصفحة لو فيها علامة — من غير ما يغيّر شكل الصفحة. */
@Composable
fun MushafBookmarkRibbon(visible: Boolean, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.testTag("mushaf_bookmark_ribbon")) {
            Box(
                modifier = Modifier
                    .size(width = 16.dp, height = 34.dp)
                    .background(Color(0xFFC9A227), RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
            )
            Box(
                modifier = Modifier
                    .size(width = 16.dp, height = 8.dp)
                    .background(Color(0xFFFBF7EC))
            )
        }
    }
}
