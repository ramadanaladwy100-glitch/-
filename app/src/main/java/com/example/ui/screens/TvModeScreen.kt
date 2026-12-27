package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.tv.TvBackground
import com.example.data.tv.TvDisplayMode
import com.example.data.tv.TvPlayback
import com.example.data.tv.TvSettings
import com.example.ui.theme.KfgqpcHafsFont
import kotlinx.coroutines.delay

/**
 * حالة عرض وضع التلفزيون — كل ما تحتاجه الشاشة للعرض الصافي دون منطق تشغيل.
 */
data class TvModeState(
    val surahName: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val totalAyahs: Int,
    val reciterName: String,
    /** نص الآية الحالية */
    val currentAyah: String,
    /** الآيات اللي بعدها في نمط «عدة آيات» */
    val nextAyahs: List<String> = emptyList(),
    val settings: TvSettings = TvSettings(),
    val playback: TvPlayback = TvPlayback(),
    val clock: String = "٠٠:٠٠",
    val hijriDate: String = "",
    val gregorianDate: String = "",
    val juz: Int = 1,
    val hizb: Int = 1,
    /** رقم صفحة المصحف (مصحف المدينة ٦٠٤ صفحة) — صفر يعني غير معروف */
    val page: Int = 0,
    val volume: Int = 8,
    val maxVolume: Int = 15,
    /** لا تتوفر ملفات آية-آية لهذا القارئ */
    val noSync: Boolean = false,
    val controlsVisible: Boolean = true,
    /** عنوان بانر الأذان عند دخول وقت الصلاة، مثال: «أذان العصر» */
    val adhanTitle: String? = null,
    /** اسم الصلاة القادمة لشريط البث العلوي والسفلي */
    val nextPrayerLabel: String = "",
    /** العد التنازلي للصلاة القادمة */
    val nextPrayerCountdown: String = ""
)

/**
 * شاشة وضع التلفزيون — بهوية بث فضائي هادئة مستوحاة من قناة المجد للقرآن الكريم:
 * خلفية حرم/مسجد بحركة سينمائية بطيئة، شريط علوي رشيق (شعار القناة + شارة البث + الساعة والصلاة القادمة)،
 * آية مركزية نقية بخط مصحف مجمع الملك فهد مع تلاشي هادئ بين الآيات، وشريط بث سفلي بمعلومات السورة والقارئ
 * وشريط أذكار متجدد بدون أي إعلانات أو صور لذوات الأرواح.
 */
@Composable
fun TvModeScreen(
    state: TvModeState,
    onToggleControls: () -> Unit = {},
    onPlayPause: () -> Unit = {},
    onNext: () -> Unit = {},
    onPrevious: () -> Unit = {},
    onExit: () -> Unit = {},
    onVolume: (Int) -> Unit = {},
    onFontScale: (Float) -> Unit = {},
    onMode: () -> Unit = {},
    onBackground: () -> Unit = {},
    onNight: () -> Unit = {},
    onClockToggle: () -> Unit = {},
    onDownloadSurah: () -> Unit = {},
    onDismissAdhan: () -> Unit = {}
) {
    val palette = tvPalette(state.settings.background, state.settings.night)

    // حركة Ken Burns هادئة للخلفية تمنح إحساس البث الفضائي الحي
    val bgMotion = rememberInfiniteTransition(label = "tv_ken_burns")
    val bgScale by bgMotion.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.075f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 26000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tv_bg_scale"
    )
    val bgPanX by bgMotion.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 32000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tv_bg_pan"
    )

    val photoRes = when (state.settings.background) {
        TvBackground.MOSQUE -> R.drawable.tv_mosque_bg
        TvBackground.KAABA -> R.drawable.bg_kaaba
        TvBackground.MADINAH -> R.drawable.bg_madinah
        TvBackground.LANTERNS -> R.drawable.bg_lanterns
        else -> null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onToggleControls() }
            .testTag("tv_mode_screen")
    ) {
        // 1) طبقة الخلفية السينمائية
        if (photoRes != null) {
            Image(
                painter = painterResource(photoRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = bgScale
                        scaleY = bgScale
                        translationX = bgPanX
                    }
            )
            // طبقة تعتيم سينمائية ناعمة بأسلوب قناة المجد (تُبقي جمال المسجد واضحة مع أعلى تباين للآية)
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.00f to Color(if (state.settings.night) 0xD9020810 else 0xB804101C),
                            0.24f to Color(if (state.settings.night) 0x99020810 else 0x7304101C),
                            0.52f to Color(if (state.settings.night) 0xAA020810 else 0x8504101C),
                            0.82f to Color(if (state.settings.night) 0xCC020810 else 0xAD04101C),
                            1.00f to Color(if (state.settings.night) 0xEB020810 else 0xDC04101C)
                        )
                    )
            )
            // إشعاع خفيف جداً خلف مركز الآية
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(palette.gold.copy(alpha = 0.08f), Color.Transparent),
                            radius = 900f
                        )
                    )
            )
        } else {
            TvBackgroundArt(palette)
            TvCornerStars(palette)
        }

        // إخفاء شريط التحكم تلقائياً بعد ٣.٥ ثوانٍ من آخر ظهور
        LaunchedEffect(state.controlsVisible) {
            if (state.controlsVisible) {
                delay(3500)
                onToggleControls()
            }
        }

        // 2) هيكل شاشة البث الرئيسي (بدون فراغ كبير أسفل الفوتر إلا عند ظهور التحكم)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (state.controlsVisible) 108.dp else 0.dp)
        ) {
            // الشريط العلوي الفضائي
            TvBroadcastHeader(state, palette)

            // بانر الأذان عند دخول وقت الصلاة
            AnimatedVisibility(
                visible = state.adhanTitle != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                TvAdhanBanner(
                    title = state.adhanTitle.orEmpty(),
                    palette = palette,
                    onDismiss = onDismissAdhan
                )
            }

            // وسط الشاشة: الآية القرآنية المهيبة بدون حدود ثقيلة
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                TvAyahFrame {
                    when {
                        state.noSync -> TvNoSyncNotice(state, palette)
                        !state.playback.playing && !state.playback.buffering && state.playback.error == null ->
                            TvWaiting(state, palette, onPlayPause)
                        else -> TvAyahText(state, palette)
                    }
                }
            }

            // الشريط السفلي (Lower-Third) + شريط الأذكار الفضائي
            TvBroadcastFooter(state, palette)
        }

        // 3) طبقة أزرار التحكم (Overlay لا يُحرّك عناصر البث)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            AnimatedVisibility(
                visible = state.controlsVisible,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                TvControls(
                    state = state,
                    palette = palette,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onExit = onExit,
                    onVolume = onVolume,
                    onFontScale = onFontScale,
                    onMode = onMode,
                    onBackground = onBackground,
                    onNight = onNight,
                    onClockToggle = onClockToggle,
                    onDownloadSurah = onDownloadSurah
                )
            }
        }

        // مؤشر تحميل رشيق
        if (state.playback.buffering) {
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.barBg,
                border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            ) {
                Text(
                    text = "جارٍ تجهيز التلاوة…",
                    color = palette.gold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }
        }

        state.playback.error?.let { err ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xCC2B0D0A),
                border = BorderStroke(1.dp, Color(0xFFFFB4A9).copy(alpha = 0.5f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 124.dp, start = 20.dp, end = 20.dp)
            ) {
                Text(
                    text = err,
                    color = Color(0xFFFFD6D0),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

// ---------------------------------------------------------------- بانر الأذان

@Composable
private fun TvAdhanBanner(title: String, palette: TvPalette, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        palette.gold.copy(alpha = 0.94f),
                        Color(0xFFF3DC96),
                        palette.gold.copy(alpha = 0.94f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable { onDismiss() }
            .padding(horizontal = 18.dp, vertical = 10.dp)
            .testTag("tv_adhan_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Campaign,
            contentDescription = null,
            tint = Color(0xFF1F1607),
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = "حان الآن موعد $title",
            color = Color(0xFF1F1607),
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.testTag("tv_adhan_banner_text")
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = "اضغط للإخفاء",
            color = Color(0xFF1F1607).copy(alpha = 0.65f),
            fontSize = 11.sp
        )
    }
}

// ---------------------------------------------------------------- الشريط العلوي (هوية قناة المجد)

@Composable
private fun TvBroadcastHeader(state: TvModeState, palette: TvPalette) {
    val pulse = rememberInfiniteTransition(label = "live_dot")
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            val compact = maxWidth < 600.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // يسار الشاشة: شعار القناة + شارة البث المباشر
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.tarteeli_logo),
                        contentDescription = "ترتيلي — قناة القرآن الكريم",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .height(if (compact) 46.dp else 56.dp)
                            .testTag("tv_logo")
                    )

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.barBg,
                        border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.50f)),
                        modifier = Modifier.testTag("tv_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .graphicsLayer { alpha = if (state.playback.playing) dotAlpha else 0.7f }
                                    .clip(CircleShape)
                                    .background(if (state.playback.playing) Color(0xFFE5484D) else palette.gold)
                            )
                            Text(
                                text = if (compact) "بث قرآني" else "قناة ترتيلي • بث قرآني",
                                color = palette.text,
                                fontSize = if (compact) 11.sp else 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // يمين الشاشة: كبسولة الساعة + الصلاة القادمة + التاريخ الهجري والميلادي
                if (state.settings.showClock) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.barBg,
                        border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.42f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // التاريخ الهجري والميلادي
                            if (!compact) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = state.hijriDate,
                                        color = palette.text,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.testTag("tv_hijri_line")
                                    )
                                    Text(
                                        text = state.gregorianDate.replace("\n", " • "),
                                        color = palette.text.copy(alpha = 0.72f),
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        modifier = Modifier.testTag("tv_date_line")
                                    )
                                }
                                HeaderDivider(palette.gold)
                            }

                            // الصلاة القادمة والعد التنازلي
                            if (state.nextPrayerLabel.isNotBlank() && state.nextPrayerCountdown.isNotBlank()) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = state.nextPrayerLabel,
                                        color = palette.gold,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = state.nextPrayerCountdown,
                                        color = palette.text,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                                HeaderDivider(palette.gold)
                            }

                            // الساعة الرقمية الهادئة
                            Text(
                                text = state.clock,
                                color = palette.gold,
                                fontSize = if (compact) 16.sp else 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                modifier = Modifier.testTag("tv_clock")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderDivider(color: Color) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(26.dp)
            .background(color.copy(alpha = 0.28f))
    )
}

// ---------------------------------------------------------------- وسط الشاشة: عرض الآية النقي

@Composable
private fun TvAyahFrame(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // سكاف ناعم جداً بدون أي حواف أو مستطيل واضح
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.28f to Color(0x28020A14),
                        0.50f to Color(0x38020A14),
                        0.72f to Color(0x28020A14),
                        1.00f to Color.Transparent
                    )
                )
        )
        content()
    }
}

@Composable
private fun TvAyahText(state: TvModeState, palette: TvPalette) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx() }.toInt()
        // Reserve room for the delicate ayah medallion underneath in single mode
        val medallionReservePx = with(density) { if (state.settings.mode == TvDisplayMode.SINGLE) 48.dp.toPx() else 0f }.toInt()
        val maxHeightPx = (with(density) { maxHeight.toPx() }.toInt() - medallionReservePx).coerceAtLeast(80)
        val base = if (state.settings.mode == TvDisplayMode.SINGLE) 54f else 28f
        val top = (base * state.settings.fontScale).coerceIn(18f, 92f)

        val textShadow = remember {
            Shadow(
                color = Color(0xF0000000),
                offset = Offset(0f, 2f),
                blurRadius = 22f
            )
        }

        AnimatedContent(
            targetState = Triple(state.surahNumber, state.ayahNumber, state.currentAyah),
            transitionSpec = {
                fadeIn(animationSpec = tween(550, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(animationSpec = tween(380, easing = FastOutSlowInEasing))
            },
            label = "tv_ayah_crossfade"
        ) { (_, ayahNum, ayahText) ->
            val fitted = remember(ayahText, maxWidthPx, maxHeightPx, top) {
                fitFontSize(measurer, ayahText, maxWidthPx, maxHeightPx, top)
            }

            if (state.settings.mode == TvDisplayMode.SINGLE) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = ayahText,
                        color = palette.text,
                        fontFamily = KfgqpcHafsFont,
                        style = TextStyle(shadow = textShadow),
                        fontSize = fitted.sp,
                        lineHeight = (fitted * 1.85f).sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tv_ayah_text")
                    )
                    // شارة رقم الآية المذهبة الهادئة
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            Modifier
                                .width(34.dp)
                                .height(1.dp)
                                .background(Brush.horizontalGradient(listOf(Color.Transparent, palette.gold.copy(alpha = 0.65f))))
                        )
                        Text(
                            text = "﴿ ${arabicNumber(ayahNum)} ﴾",
                            color = palette.gold,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(shadow = textShadow)
                        )
                        Box(
                            Modifier
                                .width(34.dp)
                                .height(1.dp)
                                .background(Brush.horizontalGradient(listOf(palette.gold.copy(alpha = 0.65f), Color.Transparent)))
                        )
                    }
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$ayahText ﴿${arabicNumber(ayahNum)}﴾",
                        color = palette.gold,
                        fontFamily = KfgqpcHafsFont,
                        style = TextStyle(shadow = textShadow),
                        fontSize = fitted.sp,
                        lineHeight = (fitted * 1.8f).sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tv_ayah_text")
                    )
                    state.nextAyahs.forEachIndexed { i, text ->
                        Text(
                            text = "$text ﴿${arabicNumber(ayahNum + i + 1)}﴾",
                            color = palette.text.copy(alpha = (0.86f - i * 0.14f).coerceAtLeast(0.56f)),
                            fontFamily = KfgqpcHafsFont,
                            style = TextStyle(shadow = textShadow),
                            fontSize = (fitted * 0.80f).sp,
                            lineHeight = (fitted * 1.5f).sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

private fun fitFontSize(
    measurer: TextMeasurer,
    text: String,
    maxWidthPx: Int,
    maxHeightPx: Int,
    startSp: Float
): Float {
    var size = startSp
    while (size > 14f) {
        val result = measurer.measure(
            text = text,
            style = TextStyle(
                fontFamily = KfgqpcHafsFont,
                fontSize = size.sp,
                lineHeight = (size * 1.85f).sp,
                textAlign = TextAlign.Center
            ),
            constraints = Constraints(maxWidth = maxWidthPx.coerceAtLeast(1))
        )
        if (result.size.height <= maxHeightPx) return size
        size -= 2f
    }
    return 14f
}

// ---------------------------------------------------------------- الشريط السفلي (Lower-Third قناة المجد + شريط الأذكار)

@Composable
private fun TvBroadcastFooter(state: TvModeState, palette: TvPalette) {
    val tickerItems = remember(state.nextPrayerLabel, state.nextPrayerCountdown, state.surahName, state.ayahNumber, state.totalAyahs) {
        buildList {
            add("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ • سُبْحَانَ اللَّهِ الْعَظِيمِ")
            if (state.nextPrayerLabel.isNotBlank() && state.nextPrayerCountdown.isNotBlank()) {
                add("الصلاة القادمة: ${state.nextPrayerLabel} بعد ${state.nextPrayerCountdown}")
            }
            add("لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ")
            add("اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ")
            add("أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ")
            if (state.totalAyahs > 0) {
                add("الآية ${arabicNumber(state.ayahNumber)} من ${arabicNumber(state.totalAyahs)} • سورة ${state.surahName}")
            }
        }
    }
    var tickerIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(tickerItems.size) {
        while (true) {
            delay(7000)
            tickerIdx = (tickerIdx + 1) % tickerItems.size.coerceAtLeast(1)
        }
    }

    val fraction = if (state.totalAyahs > 0) {
        (state.ayahNumber.toFloat() / state.totalAyahs).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tv_footer")
    ) {
        // شريط التقدم الذهبي الرفيع على الحافة العلوية لشريط البث
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(palette.gold.copy(alpha = 0.20f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(palette.gold.copy(alpha = 0.6f), palette.gold, Color(0xFFFFF6DC))
                        )
                    )
            )
        }

        // شريط Lower-Third الرئيسي
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.barBg)
                .padding(horizontal = 22.dp, vertical = 9.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // يسار: الجزء / الحزب / الصفحة
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FooterMetaChip(label = "الجزء", value = arabicNumber(state.juz), palette = palette)
                        if (state.hizb > 0) {
                            HeaderDivider(palette.gold)
                            FooterMetaChip(label = "الحزب", value = arabicNumber(state.hizb), palette = palette)
                        }
                        if (state.page > 0) {
                            HeaderDivider(palette.gold)
                            FooterMetaChip(
                                label = "الصفحة",
                                value = arabicNumber(state.page),
                                palette = palette,
                                valueTag = "tv_page"
                            )
                        }
                    }

                    // الوسط: اسم السورة بخط بارز داخل شريط مدبب ذهبي
                    val surahShape = remember { PointedShape(14.dp) }
                    Box(
                        modifier = Modifier
                            .clip(surahShape)
                            .background(palette.gold.copy(alpha = 0.14f))
                            .border(1.2.dp, palette.gold.copy(alpha = 0.85f), surahShape)
                            .padding(horizontal = 28.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "سُورَةُ ${state.surahName}",
                            color = palette.gold,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            modifier = Modifier.testTag("tv_surah_name")
                        )
                    }

                    // يمين: اسم القارئ
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("تلاوة القارئ", color = palette.gold.copy(alpha = 0.8f), fontSize = 10.sp)
                            Text(
                                text = state.reciterName,
                                color = palette.text,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(palette.gold.copy(alpha = 0.16f))
                                .border(1.dp, palette.gold.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = null,
                                tint = palette.gold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // شريط الأذكار الفضائي الهادئ أسفل Lower-Third
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xEB020912))
                .border(BorderStroke(0.5.dp, palette.gold.copy(alpha = 0.20f)))
                .padding(horizontal = 20.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = tickerItems.getOrElse(tickerIdx) { "" },
                transitionSpec = {
                    fadeIn(tween(500)) togetherWith fadeOut(tween(400))
                },
                label = "tv_ticker_fade"
            ) { msg ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Canvas(Modifier.size(10.dp)) {
                        drawEightStar(Offset(size.width / 2f, size.height / 2f), size.minDimension / 2f, palette.gold, filled = true)
                    }
                    Text(
                        text = msg,
                        color = palette.text.copy(alpha = 0.88f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Canvas(Modifier.size(10.dp)) {
                        drawEightStar(Offset(size.width / 2f, size.height / 2f), size.minDimension / 2f, palette.gold, filled = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun FooterMetaChip(
    label: String,
    value: String,
    palette: TvPalette,
    valueTag: String? = null
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = palette.gold.copy(alpha = 0.78f), fontSize = 10.sp)
        Text(
            text = value,
            color = palette.text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = if (valueTag != null) Modifier.testTag(valueTag) else Modifier
        )
    }
}

// ---------------------------------------------------------------- حالات التوقف وعدم المزامنة

@Composable
private fun TvWaiting(state: TvModeState, palette: TvPalette, onPlayPause: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Canvas(Modifier.size(78.dp)) {
            drawEightStar(Offset(size.width / 2, size.height / 2), size.minDimension / 2 - 2.dp.toPx(), palette.gold.copy(alpha = 0.8f), filled = false)
            drawEightStar(Offset(size.width / 2, size.height / 2), size.minDimension / 3, palette.gold.copy(alpha = 0.32f), filled = true)
        }
        Text(
            text = "سورة ${state.surahName}",
            color = palette.gold,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = KfgqpcHafsFont
        )
        Text(
            text = "البث متوقف مؤقتاً",
            color = palette.text.copy(alpha = 0.75f),
            fontSize = 13.sp
        )
        Surface(
            onClick = onPlayPause,
            shape = CircleShape,
            color = palette.gold.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.65f)),
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "تشغيل", tint = palette.gold, modifier = Modifier.size(22.dp))
                Text("استئناف التلاوة", color = palette.gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TvNoSyncNotice(state: TvModeState, palette: TvPalette) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.testTag("tv_no_sync")
    ) {
        Text(
            text = "سورة ${state.surahName}",
            color = palette.gold,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = KfgqpcHafsFont
        )
        Text(
            text = "لا تتوفر مزامنة دقيقة لهذا القارئ",
            color = Color(0xFFFFC9A3),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "ملفات الآيات غير متاحة للقارئ «${state.reciterName}»، اختر قارئاً آخر من المشغل للاستمتاع بالبث المتزامن.",
            color = palette.text.copy(alpha = 0.78f),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 18.dp)
        )
        Text(
            text = state.currentAyah,
            color = palette.text.copy(alpha = 0.92f),
            fontFamily = KfgqpcHafsFont,
            fontSize = 22.sp,
            lineHeight = 38.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
    }
}

// ---------------------------------------------------------------- وحدة التحكم العائمة

@Composable
private fun TvControls(
    state: TvModeState,
    palette: TvPalette,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExit: () -> Unit,
    onVolume: (Int) -> Unit,
    onFontScale: (Float) -> Unit,
    onMode: () -> Unit,
    onBackground: () -> Unit,
    onNight: () -> Unit,
    onClockToggle: () -> Unit,
    onDownloadSurah: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xF5030B16))
            .border(BorderStroke(0.5.dp, palette.gold.copy(alpha = 0.35f)))
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("tv_controls")
    ) {
        val compact = maxWidth < 620.dp
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (compact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    IconButton(onClick = onExit, modifier = Modifier.testTag("tv_exit")) {
                        Icon(Icons.Default.Close, contentDescription = "خروج من وضع التلفزيون", tint = palette.gold)
                    }
                    IconButton(onClick = onPrevious, modifier = Modifier.testTag("tv_prev")) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "الآية السابقة", tint = palette.text, modifier = Modifier.size(28.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(palette.gold)
                            .clickable { onPlayPause() }
                            .testTag("tv_play_pause"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (state.playback.playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (state.playback.playing) "إيقاف مؤقت" else "تشغيل",
                            tint = Color(0xFF1F1607),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = onNext, modifier = Modifier.testTag("tv_next")) {
                        Icon(Icons.Default.SkipNext, contentDescription = "الآية التالية", tint = palette.text, modifier = Modifier.size(28.dp))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    TvChip(if (state.settings.night) "نهاري" else "ليلي", palette, onNight)
                    TvChip("الساعة", palette, onClockToggle, active = state.settings.showClock)
                    TvChip(if (state.settings.mode == TvDisplayMode.SINGLE) "عدة آيات" else "آية واحدة", palette, onMode)
                    TvChip(state.settings.background.label, palette, onBackground)
                    TvChip("تنزيل", palette, onDownloadSurah)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(onClick = onExit, modifier = Modifier.testTag("tv_exit")) {
                            Icon(Icons.Default.Close, contentDescription = "خروج من وضع التلفزيون", tint = palette.gold)
                        }
                        TvChip(
                            label = if (state.settings.night) "نهاري" else "ليلي",
                            palette = palette,
                            onClick = onNight,
                            icon = if (state.settings.night) Icons.Default.WbSunny else Icons.Default.NightlightRound
                        )
                        TvChip(
                            label = "الساعة",
                            palette = palette,
                            onClick = onClockToggle,
                            active = state.settings.showClock,
                            icon = Icons.Default.Schedule
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = onPrevious, modifier = Modifier.testTag("tv_prev")) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "الآية السابقة", tint = palette.text, modifier = Modifier.size(30.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(palette.gold)
                                .clickable { onPlayPause() }
                                .testTag("tv_play_pause"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (state.playback.playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (state.playback.playing) "إيقاف مؤقت" else "تشغيل",
                                tint = Color(0xFF1F1607),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        IconButton(onClick = onNext, modifier = Modifier.testTag("tv_next")) {
                            Icon(Icons.Default.SkipNext, contentDescription = "الآية التالية", tint = palette.text, modifier = Modifier.size(30.dp))
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TvChip(
                            label = if (state.settings.mode == TvDisplayMode.SINGLE) "عدة آيات" else "آية واحدة",
                            palette = palette,
                            onClick = onMode,
                            icon = Icons.Default.ViewAgenda
                        )
                        TvChip(
                            label = state.settings.background.label,
                            palette = palette,
                            onClick = onBackground,
                            icon = Icons.Default.Landscape
                        )
                        TvChip(
                            label = "نزّل السورة",
                            palette = palette,
                            onClick = onDownloadSurah,
                            icon = Icons.Default.Download
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.VolumeUp, contentDescription = "الصوت", tint = palette.text.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                Slider(
                    value = state.volume.toFloat(),
                    onValueChange = { onVolume(it.toInt()) },
                    valueRange = 0f..state.maxVolume.toFloat().coerceAtLeast(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = palette.gold,
                        activeTrackColor = palette.gold,
                        inactiveTrackColor = palette.text.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.weight(1f).testTag("tv_volume")
                )
                IconButton(onClick = { onFontScale(state.settings.fontScale - 0.1f) }) {
                    Text("أ−", color = palette.text.copy(alpha = 0.88f), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = { onFontScale(state.settings.fontScale + 0.1f) }) {
                    Text("أ+", color = palette.gold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TvChip(
    label: String,
    palette: TvPalette,
    onClick: () -> Unit,
    active: Boolean = false,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (active) palette.gold.copy(alpha = 0.22f) else palette.text.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, palette.gold.copy(alpha = if (active) 0.65f else 0.24f)),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = if (active) palette.gold else palette.text.copy(alpha = 0.85f), modifier = Modifier.size(14.dp))
            }
            Text(label, color = if (active) palette.gold else palette.text.copy(alpha = 0.92f), fontSize = 11.sp, maxLines = 1)
        }
    }
}

// ---------------------------------------------------------------- الألوان والزخارف

private data class TvPalette(
    val background: Brush,
    val gold: Color,
    val text: Color,
    val pattern: Color,
    val barBg: Color
)

private fun tvPalette(background: TvBackground, night: Boolean): TvPalette {
    val top: Color
    val bottom: Color
    val gold: Color
    val pattern: Color
    val barBg: Color
    when (background) {
        TvBackground.MOSQUE -> {
            top = Color(0xFF0A2440); bottom = Color(0xFF041120); gold = Color(0xFFE7C878); pattern = Color(0xFF1B3556); barBg = Color(0xD9061628)
        }
        TvBackground.KAABA -> {
            top = Color(0xFF111820); bottom = Color(0xFF05080B); gold = Color(0xFFE8C96F); pattern = Color(0xFF28323D); barBg = Color(0xDB080D12)
        }
        TvBackground.MADINAH -> {
            top = Color(0xFF072B21); bottom = Color(0xFF03140F); gold = Color(0xFFE3C873); pattern = Color(0xFF144B3C); barBg = Color(0xDB051E17)
        }
        TvBackground.LANTERNS -> {
            top = Color(0xFF22180E); bottom = Color(0xFF0E0A06); gold = Color(0xFFF0C66B); pattern = Color(0xFF3E2D1A); barBg = Color(0xDB17100A)
        }
        TvBackground.NIGHT_GOLD -> {
            top = Color(0xFF0A1B33); bottom = Color(0xFF04101F); gold = Color(0xFFD9B45A); pattern = Color(0xFF1B3556); barBg = Color(0xDB071528)
        }
        TvBackground.EMERALD -> {
            top = Color(0xFF07281F); bottom = Color(0xFF03150F); gold = Color(0xFFD6BE6A); pattern = Color(0xFF12483A); barBg = Color(0xDB051B14)
        }
        TvBackground.ROYAL -> {
            top = Color(0xFF1B1436); bottom = Color(0xFF0C0820); gold = Color(0xFFCBB27A); pattern = Color(0xFF2E2354); barBg = Color(0xDB120D26)
        }
        TvBackground.SAND -> {
            top = Color(0xFF2A2016); bottom = Color(0xFF16100A); gold = Color(0xFFE0BE72); pattern = Color(0xFF43331F); barBg = Color(0xDB1B140E)
        }
        TvBackground.BLACK_GOLD -> {
            top = Color(0xFF0B0B0C); bottom = Color(0xFF000000); gold = Color(0xFFD9B45A); pattern = Color(0xFF1C1C1F); barBg = Color(0xE00A0A0C)
        }
    }
    val text = if (night) Color(0xFFE6DEC9) else Color(0xFFFBF6EA)
    return TvPalette(
        background = Brush.verticalGradient(listOf(top, bottom)),
        gold = if (night) gold.copy(alpha = 0.80f) else gold,
        text = if (night) text.copy(alpha = 0.86f) else text,
        pattern = pattern.copy(alpha = if (night) 0.48f else 0.78f),
        barBg = barBg
    )
}

@Composable
private fun TvBackgroundArt(palette: TvPalette) {
    Canvas(Modifier.fillMaxSize()) {
        val step = 74.dp.toPx()
        var y = 0f
        var row = 0
        while (y < size.height + step) {
            var x = if (row % 2 == 0) 0f else step / 2
            while (x < size.width + step) {
                drawEightStar(Offset(x, y), step * 0.28f, palette.pattern.copy(alpha = 0.55f), filled = false)
                x += step
            }
            y += step
            row++
        }
        drawCircle(
            brush = Brush.radialGradient(
                listOf(palette.gold.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(size.width / 2, size.height / 2),
                radius = size.minDimension * 0.72f
            ),
            radius = size.minDimension * 0.72f,
            center = Offset(size.width / 2, size.height / 2)
        )
    }
}

@Composable
private fun TvCornerStars(palette: TvPalette) {
    Canvas(Modifier.fillMaxSize()) {
        val r = 16.dp.toPx()
        listOf(
            Offset(r * 1.6f, r * 1.6f),
            Offset(size.width - r * 1.6f, r * 1.6f),
            Offset(r * 1.6f, size.height - r * 1.6f),
            Offset(size.width - r * 1.6f, size.height - r * 1.6f)
        ).forEach { drawEightStar(it, r, palette.gold.copy(alpha = 0.25f), filled = false) }
    }
}

private fun DrawScope.drawEightStar(center: Offset, radius: Float, color: Color, filled: Boolean) {
    val path = Path()
    val sides = 8
    for (i in 0 until sides) {
        val angle = (Math.PI / 4) * i - Math.PI / 2
        val innerAngle = angle + Math.PI / 8
        val outerX = center.x + radius * Math.cos(angle).toFloat()
        val outerY = center.y + radius * Math.sin(angle).toFloat()
        val innerR = radius * 0.62f
        val innerX = center.x + innerR * Math.cos(innerAngle).toFloat()
        val innerY = center.y + innerR * Math.sin(innerAngle).toFloat()
        if (i == 0) path.moveTo(outerX, outerY) else path.lineTo(outerX, outerY)
        path.lineTo(innerX, innerY)
    }
    path.close()
    if (filled) drawPath(path, color) else drawPath(path, color, style = Stroke(width = 1.2.dp.toPx()))
}

// ---------------------------------------------------------------- أدوات

internal fun arabicNumber(value: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return value.toString().map { if (it in '0'..'9') digits[it - '0'] else it }.joinToString("")
}

internal fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

private class PointedShape(private val tip: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val t = with(density) { tip.toPx() }.coerceAtMost(size.width / 3f)
        val mid = size.height / 2f
        val path = Path().apply {
            moveTo(0f, mid)
            lineTo(t, 0f)
            lineTo(size.width - t, 0f)
            lineTo(size.width, mid)
            lineTo(size.width - t, size.height)
            lineTo(t, size.height)
            close()
        }
        return Outline.Generic(path)
    }
}
