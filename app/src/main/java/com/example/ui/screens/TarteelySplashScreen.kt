package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * شاشة افتتاحية أنيقة وسريعة (حوالي 1.2 ثانية) تحمل شعار ترتيلي
 * وزخرفة هندسية إسلامية بدون صور لذوات أرواح، مع إمكانية تخطيها فورًا بلمسة.
 */
@Composable
fun TarteelySplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val logoScale = remember { Animatable(0.84f) }
    val contentAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
        launch {
            contentAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
        }
        delay(1250)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF06261E),
                        Color(0xFF0B4639),
                        Color(0xFF072D24)
                    )
                )
            )
            .clickable { onFinished() }
            .testTag("tarteely_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        // زخرفة هندسية إسلامية خفيفة في الخلفية
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r1 = size.minDimension * 0.42f
            val r2 = size.minDimension * 0.56f
            drawCircle(
                color = GoldAccent.copy(alpha = 0.08f),
                radius = r1,
                center = Offset(cx, cy),
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = GoldAccent.copy(alpha = 0.05f),
                radius = r2,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )
            // قوس زخرفي لطيف أعلى الشاشة
            val arch = Path().apply {
                moveTo(0f, size.height * 0.14f)
                quadraticBezierTo(cx, -size.height * 0.02f, size.width, size.height * 0.14f)
            }
            drawPath(arch, GoldAccent.copy(alpha = 0.12f), style = Stroke(width = 1.5.dp.toPx()))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .alpha(contentAlpha.value)
        ) {
            Box(
                modifier = Modifier
                    .scale(logoScale.value)
                    .size(116.dp)
                    .clip(CircleShape)
                    .border(2.5.dp, GoldAccent.copy(alpha = 0.78f), CircleShape)
                    .background(Color(0xFF0A392E)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_app_tarteeli),
                    contentDescription = "شعار ترتيلي",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }

            Text(
                text = "ترتيلي",
                fontSize = 38.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFFBF3DA),
                letterSpacing = 1.sp
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(GoldAccent.copy(alpha = 0.15f))
                    .border(1.dp, GoldAccent.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(horizontal = 18.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "رفيقك اليومي مع القرآن والصلاة والأذكار",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GoldAccent,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "﴿ وَرَتِّلِ الْقُرْآنَ تَرْتِيلًا ﴾",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
            Text(
                text = "سورة المزمل • آية ٤",
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.55f)
            )
        }

        Text(
            text = "مجاني • بدون إعلانات • يعمل دون إنترنت",
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.52f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 26.dp)
                .alpha(contentAlpha.value)
        )
    }
}
