package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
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
 * ميدالية ذهبية (من صورة المستخدم، مقصوصة على خلفية شفافة) حواليها سبحة عناقيد.
 * كل دوسة بتلف السبحة عنقلة واحدة. اللف بيشتغل وقت الدوسة بس، والسبحة مرسومة على Canvas
 * ومش قابلة للدوس، فمابتاكلش الدوسة من الميدالية.
 */
@Composable
fun MedallionTapButton(
    modifier: Modifier = Modifier,
    diameter: Dp = 148.dp,
    beadCount: Int = 33,
    centreText: String? = null,
    centreImage: Int? = null,
    centreSubText: String? = null,
    progress: Float? = null,
    onTap: () -> Unit = {}
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    val step = 360f / beadCount
    val ringSize = diameter + 34.dp
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, label = "medallionScale")

    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        Canvas(Modifier.size(ringSize).testTag("misbaha_ring")) {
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
                drawCircle(GoldLight, radius = bead * 1.7f, center = Offset(cx, cy - r))
                drawCircle(GoldAccent, radius = bead * 1.1f, center = Offset(cx, cy - r))
            }
            if (progress != null) {
                drawArc(
                    color = GoldLight,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    style = Stroke(width = 5.dp.toPx())
                )
            }
        }
        Box(
            modifier = Modifier
                .size(diameter)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .clip(CircleShape)
                .clickable(interactionSource = interaction, indication = null) {
                    try { view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP) } catch (_: Exception) {}
                    scope.launch { rotation.animateTo(rotation.value + step, tween(320, easing = FastOutSlowInEasing)) }
                    onTap()
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(com.example.R.drawable.medallion),
                contentDescription = null,
                modifier = Modifier.fillMaxSize()
            )
            if (centreImage != null) {
                // صورة المستخدم (خط الصلاة على النبي) بخلفية شفافة: بتتحط في النص بحجم مناسب
                // وبتتقصّ لجوّه الصورة نفسها (Fit) فمش بتتمط ولا تتقص ولا تخرج عن الزر.
                Image(
                    painter = painterResource(centreImage),
                    contentDescription = "الصلاة على النبي",
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    modifier = Modifier
                        .size(diameter * 0.62f)
                        .testTag("salawat_calligraphy")
                )
            } else if (centreText != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        centreText,
                        fontSize = (diameter.value * 0.20f).sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    if (centreSubText != null) Text(
                        centreSubText,
                        fontSize = (diameter.value * 0.085f).sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

/** زر الصلاة على النبي: الميدالية + السبحة + عدّاد المرات. */
@Composable
fun SalawatMedallionButton(
    modifier: Modifier = Modifier,
    diameter: Dp = 148.dp,
    beadCount: Int = 33,
    onTap: () -> Unit = {}
) {
    val ctx = LocalContext.current
    var taps by remember { mutableIntStateOf(SalawatPrefs.medallionTaps(ctx)) }
    // مكافأة كل ١٠٠ مرة: كليب «بارك الله فيك» + بانر
    var showReward by remember { mutableStateOf(false) }
    var rewardLast by remember { mutableIntStateOf(taps) }
    LaunchedEffect(taps) {
        if (taps > rewardLast && taps > 0 && taps % 100 == 0) {
            com.example.data.audio.RewardSound.play(ctx)
            showReward = true
            kotlinx.coroutines.delay(1700)
            showReward = false
        }
        rewardLast = taps
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        com.example.ui.components.RewardBanner(visible = showReward)
        MedallionTapButton(
            diameter = diameter,
            beadCount = beadCount,
            centreImage = com.example.R.drawable.salawat_calligraphy,
            modifier = Modifier.testTag("salawat_medallion")
        ) {
            SalawatPrefs.addMedallionTap(ctx)
            taps += 1
            onTap()
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "دوس على الميدالية — $taps مرة",
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(
            onClick = {
                SalawatPrefs.resetMedallionTaps(ctx)
                taps = 0
            },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            modifier = Modifier.height(28.dp).testTag("salawat_counter_reset")
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(4.dp))
            Text("تصفير العدّاد", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}
