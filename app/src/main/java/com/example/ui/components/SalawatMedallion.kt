package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.notifications.SalawatPrefs
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/**
 * زر الصلاة على النبي: ميدالية ذهبية على خلفية شفافة، حواليها سبحة عناقيد
 * بتلف عنقلة واحدة كل مرة يدوس. اللف بيتحرك وقت الدوسة بس (مفيش أنيميشن شغال على الفاضي).
 */
@Composable
fun SalawatMedallionButton(
    modifier: Modifier = Modifier,
    diameter: Dp = 148.dp,
    beadCount: Int = 33,
    onTap: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    var taps by remember { mutableIntStateOf(SalawatPrefs.medallionTaps(ctx)) }
    val step = 360f / beadCount
    val ringSize = diameter + 34.dp

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            // سبحة العناقيد
            Canvas(Modifier.size(ringSize).testTag("salawat_misbaha_ring")) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension / 2f - 5.dp.toPx()
                val bead = (size.minDimension * 0.030f).coerceAtLeast(2.6.dp.toPx())
                rotate(rotation.value, pivot = Offset(cx, cy)) {
                    for (i in 0 until beadCount) {
                        val a = (2.0 * Math.PI * i / beadCount)
                        val x = cx + r * cos(a).toFloat()
                        val y = cy + r * sin(a).toFloat()
                        drawCircle(GoldAccent, radius = bead, center = Offset(x, y))
                        drawCircle(GoldLight, radius = bead * 0.45f, center = Offset(x - bead * 0.3f, y - bead * 0.3f))
                    }
                    // العنقلة الكبيرة (القطعة الأم) عند أعلى السبحة
                    drawCircle(GoldLight, radius = bead * 1.7f, center = Offset(cx, cy - r))
                    drawCircle(GoldAccent, radius = bead * 1.1f, center = Offset(cx, cy - r))
                }
            }
            Image(
                painter = painterResource(com.example.R.drawable.medallion),
                contentDescription = "الصلاة على النبي ﷺ",
                modifier = Modifier
                    .size(diameter)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        try { view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP) } catch (_: Exception) {}
                        scope.launch {
                            rotation.animateTo(rotation.value + step, tween(durationMillis = 320, easing = FastOutSlowInEasing))
                        }
                        SalawatPrefs.addMedallionTap(ctx); taps += 1
                        onTap()
                    }
                    .testTag("salawat_medallion")
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "ﷺ",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("salawat_glyph")
        )
        Text(
            "دوس على الميدالية — $taps مرة",
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}
