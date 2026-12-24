package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.more.HijriUtils
import com.example.data.tv.TvAyahPlayer
import com.example.data.tv.TvBackground
import com.example.data.tv.TvDisplayMode
import com.example.data.tv.TvPlayback
import com.example.data.tv.TvPrefs
import com.example.data.tv.TvSettings
import com.example.ui.theme.KfgqpcHafsFont
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * حالة عرض وضع التلفزيون — كل حاجة الشاشة محتاجاها، من غير أي منطق تشغيل،
 * عشان الشاشة تتختبر وتترسم (Roborazzi) من غير صوت حقيقي.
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
    /** رقم صفحة المصحف (مصحف المدينة ٦٠٤ صفحة) — صفر يعني مش معروف فنخبّي الخانة */
    val page: Int = 0,
    val volume: Int = 8,
    val maxVolume: Int = 15,
    /** مفيش ملفات آية-آية للقارئ ده */
    val noSync: Boolean = false,
    val controlsVisible: Boolean = true,
    /** عنوان بانر الأذان لما يدخل وقت الصلاة، مثال: «أذان العصر» */
    val adhanTitle: String? = null
)

/**
 * شاشة وضع التلفزيون: عرض قرآني كامل الشاشة، كحلي وذهبي، بزخارف هندسية مرسومة بالكود
 * (مفيش أي صور لذوات الأرواح)، بخط مصحف مجمع الملك فهد، والآية اللي بتتقال هي اللي
 * معروضة ومميزة.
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
        // الخلفية: صورة المسجد اللي رمضان بعتها زي ما هي، أو الزخرفة المرسومة للخلفيات التانية
        if (state.settings.background == TvBackground.MOSQUE) {
            Image(
                painter = androidx.compose.ui.res.painterResource(com.example.R.drawable.tv_mosque_bg),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop
            )
            // طبقة تعتيم خفيفة عشان النصوص الذهبية تبان فوق المسجد
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0x33000B18))
            )
        } else {
            TvBackgroundArt(palette)
            TvCornerStars(palette)
        }

        Column(Modifier.fillMaxSize()) {
            // الشريط العلوي: السورة + الساعة + التاريخ
            TvHeader(state, palette)

            // بانر الأذان: بيظهر من وقت الصلاة ويفضل لحد ما الأذان يخلص (فوق الآية، مش فوقها)
            AnimatedVisibility(
                visible = state.adhanTitle != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                TvAdhanBanner(
                    title = state.adhanTitle.orEmpty(),
                    palette = palette,
                    onDismiss = onDismissAdhan
                )
            }

            // وسط الشاشة: الآية جوه إطار قرآني زخرفي
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                TvAyahFrame(palette) {
                    if (state.noSync) {
                        TvNoSyncNotice(state, palette)
                    } else if (!state.playback.playing && !state.playback.buffering && state.playback.error == null) {
                        TvWaiting(state, palette, onPlayPause)
                    } else {
                        TvAyahText(state, palette)
                    }
                }
            }

            // الشريط السفلي: معلومات التلاوة
            TvFooter(state, palette)

            // أدوات التحكم تحت الشريط السفلي — مش فوقه، عشان ما يحصلش تراكب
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


        if (state.playback.buffering) {
            Text(
                text = "بيتجهّز…",
                color = palette.gold,
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
            )
        }
        state.playback.error?.let { err ->
            Text(
                text = err,
                color = Color(0xFFFFB4A9),
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 130.dp)
            )
        }
    }
}

// ---------------------------------------------------------------- بانر الأذان

@Composable
private fun TvAdhanBanner(title: String, palette: TvPalette, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        palette.gold.copy(alpha = 0.92f),
                        palette.gold.copy(alpha = 0.62f),
                        palette.gold.copy(alpha = 0.92f)
                    )
                )
            )
            .border(1.dp, palette.text.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .clickable { onDismiss() }
            .padding(horizontal = 18.dp, vertical = 10.dp)
            .testTag("tv_adhan_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Campaign,
            contentDescription = null,
            tint = Color(0xFF20160A),
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            color = Color(0xFF20160A),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag("tv_adhan_banner_text")
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = "اضغط للإخفاء",
            color = Color(0xFF20160A).copy(alpha = 0.6f),
            fontSize = 10.sp
        )
    }
}

// ---------------------------------------------------------------- الهيدر والفوتر

@Composable
private fun TvHeader(state: TvModeState, palette: TvPalette) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // فوق يمين: شارة «وضع التلفزيون» — فوق شمال: لوجو ترتيلي
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TvLiveBadge(palette)
            TvLogo(palette)
        }

        // شريط وسط: تاريخ ميلادي + ساعة + هجري في إطار ذهبي مدبب
        if (state.settings.showClock) {
            TvGoldBar(palette, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = state.gregorianDate,
                        color = palette.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.testTag("tv_date_line")
                    )
                    Text(
                        text = state.clock,
                        color = palette.gold,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("tv_clock")
                    )
                    Text(
                        text = state.hijriDate,
                        color = palette.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** شارة الحالة فوق يمين بنفس إطار القالب الذهبي */
@Composable
private fun TvLiveBadge(palette: TvPalette) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xCC081A2E),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, palette.gold),
        modifier = Modifier.testTag("tv_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Tv,
                contentDescription = null,
                tint = palette.gold,
                modifier = Modifier.size(16.dp)
            )
            Text("وضع التلفزيون", color = palette.gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** اللوجو فوق شمال: صورة اللوجو الأصلية (ترتيلي + القوس + المصحف + الشعار) بخلفية شفافة */
@Composable
private fun TvLogo(palette: TvPalette) {
    Image(
        painter = androidx.compose.ui.res.painterResource(com.example.R.drawable.tarteeli_logo),
        contentDescription = "ترتيلي — مع القرآن حياة أجمل",
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .height(64.dp)
            .testTag("tv_logo")
    )
}

/** إطار ذهبي مدبب زي القالب */
@Composable
private fun TvGoldBar(palette: TvPalette, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xCC081A2E))
            .border(1.5.dp, palette.gold, RoundedCornerShape(8.dp))
    ) { content() }
}

@Composable
private fun TvFooter(state: TvModeState, palette: TvPalette) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 6.dp)
            .testTag("tv_footer")
    ) {
        // شريط سفلي: القارئ (يمين) + السورة في إطار ذهبي وسط + الجزء والصفحة (شمال)
        TvGoldBar(palette, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = null,
                        tint = palette.gold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text("القارئ", color = palette.gold.copy(alpha = 0.8f), fontSize = 10.sp)
                        Text(
                            text = state.reciterName,
                            color = palette.text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                // السورة في إطار ذهبي وسط
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.5.dp, palette.gold, RoundedCornerShape(6.dp))
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "سورة ${state.surahName}",
                        color = palette.gold,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        modifier = Modifier.testTag("tv_surah_name")
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("الجزء", color = palette.gold.copy(alpha = 0.8f), fontSize = 10.sp)
                        Text(
                            text = arabicNumber(state.juz),
                            color = palette.text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    // رقم الصفحة بس لما يكون معروف: رقم غلط أسوأ من مفيش رقم
                    if (state.page > 0) {
                        Spacer(Modifier.width(14.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text("الصفحة", color = palette.gold.copy(alpha = 0.8f), fontSize = 10.sp)
                            Text(
                                text = arabicNumber(state.page),
                                color = palette.text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("tv_page")
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        // شريط التقدم رفيع تحت خالص بلمعة ذهبية
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(palette.gold.copy(alpha = 0.18f))
        ) {
            val fraction = if (state.totalAyahs > 0) (state.ayahNumber.toFloat() / state.totalAyahs).coerceIn(0f, 1f) else 0f
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(4.dp)
                    .background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            listOf(palette.gold.copy(alpha = 0.65f), palette.gold, Color.White.copy(alpha = 0.9f))
                        )
                    )
            )
        }
    }
}

private fun cachedLabel(state: TvModeState): String {
    val total = state.playback.totalAyahs
    if (total <= 0) return ""
    val done = state.playback.cachedAyahs
    return if (done >= total) "محفوظة على الجهاز" else "بيتحمّل ${arabicNumber(done)}/${arabicNumber(total)}"
}

// ---------------------------------------------------------------- وسط الشاشة

@Composable
private fun TvAyahFrame(palette: TvPalette, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val inset = 6.dp.toPx()
            val w = size.width - inset * 2
            val h = size.height - inset * 2
            // إطار خارجي رقيق
            drawRoundRect(
                color = palette.gold.copy(alpha = 0.35f),
                topLeft = Offset(inset, inset),
                size = Size(w, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()),
                style = Stroke(width = 1.5.dp.toPx())
            )
            // إطار داخلي
            val i2 = inset + 6.dp.toPx()
            drawRoundRect(
                color = palette.gold.copy(alpha = 0.18f),
                topLeft = Offset(i2, i2),
                size = Size(size.width - i2 * 2, size.height - i2 * 2),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
            // نجوم ثمانية في الأركان
            val starR = 7.dp.toPx()
            listOf(
                Offset(i2 + starR * 2, i2 + starR * 2),
                Offset(size.width - i2 - starR * 2, i2 + starR * 2),
                Offset(i2 + starR * 2, size.height - i2 - starR * 2),
                Offset(size.width - i2 - starR * 2, size.height - i2 - starR * 2)
            ).forEach { c ->
                drawEightStar(c, starR, palette.gold.copy(alpha = 0.7f), filled = false)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 26.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun TvAyahText(state: TvModeState, palette: TvPalette) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx() }.toInt()
        val maxHeightPx = with(density) { maxHeight.toPx() }.toInt()
        val base = if (state.settings.mode == TvDisplayMode.SINGLE) 46f else 26f
        val top = (base * state.settings.fontScale).coerceIn(18f, 96f)

        // ملاءمة تلقائية: بنكبّر الخط على قد ما يقدر من غير ما الآية تتقص
        val fitted = remember(state.currentAyah, maxWidthPx, maxHeightPx, top) {
            fitFontSize(measurer, state.currentAyah, maxWidthPx, maxHeightPx, top)
        }

        if (state.settings.mode == TvDisplayMode.SINGLE) {
            Text(
                text = state.currentAyah,
                color = palette.text,
                fontFamily = KfgqpcHafsFont,
                fontSize = fitted.sp,
                lineHeight = (fitted * 1.85f).sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tv_ayah_text")
            )
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = state.currentAyah,
                    color = palette.gold,
                    fontFamily = KfgqpcHafsFont,
                    fontSize = fitted.sp,
                    lineHeight = (fitted * 1.8f).sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tv_ayah_text")
                )
                state.nextAyahs.forEachIndexed { i, text ->
                    Text(
                        text = text,
                        color = palette.text.copy(alpha = 0.55f - i * 0.12f),
                        fontFamily = KfgqpcHafsFont,
                        fontSize = (fitted * 0.82f).sp,
                        lineHeight = (fitted * 1.5f).sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/** أكبر حجم خط يخلي الآية تدخل في المساحة من غير قص */
private fun fitFontSize(
    measurer: androidx.compose.ui.text.TextMeasurer,
    text: String,
    maxWidthPx: Int,
    maxHeightPx: Int,
    startSp: Float
): Float {
    var size = startSp
    while (size > 12f) {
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
    return 12f
}

@Composable
private fun TvWaiting(state: TvModeState, palette: TvPalette, onPlayPause: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Canvas(Modifier.size(84.dp)) {
            drawEightStar(Offset(size.width / 2, size.height / 2), size.minDimension / 2 - 2.dp.toPx(), palette.gold.copy(alpha = 0.8f), filled = false)
            drawEightStar(Offset(size.width / 2, size.height / 2), size.minDimension / 3, palette.gold.copy(alpha = 0.35f), filled = true)
        }
        Text(
            text = "سورة ${state.surahName}",
            color = palette.gold,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = KfgqpcHafsFont
        )
        Text(
            text = "التلاوة متوقفة",
            color = palette.text.copy(alpha = 0.7f),
            fontSize = 13.sp
        )
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(palette.gold.copy(alpha = 0.15f))
                .clickable { onPlayPause() }
                .padding(horizontal = 22.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = "تشغيل", tint = palette.gold, modifier = Modifier.size(22.dp))
            Text("اضغط للتشغيل", color = palette.gold, fontSize = 13.sp)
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
            text = "مفيش مزامنة دقيقة للقارئ ده",
            color = Color(0xFFFFC9A3),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "ملفات الآيات مش متاحة للقارئ «${state.reciterName}»، فمش بنعرض تمييز آية عشان ما نضلّش. اختار قارئ تاني من المشغل، أو اقرأ النص من المصحف.",
            color = palette.text.copy(alpha = 0.75f),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 18.dp)
        )
        Text(
            text = state.currentAyah,
            color = palette.text.copy(alpha = 0.9f),
            fontFamily = KfgqpcHafsFont,
            fontSize = 20.sp,
            lineHeight = 36.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
    }
}

// ---------------------------------------------------------------- أدوات التحكم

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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, palette.scrim)
                )
            )
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("tv_controls"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // أزرار جانبية: خروج / خلفية / وضع ليلي
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onExit, modifier = Modifier.testTag("tv_exit")) {
                    Icon(Icons.Default.Close, contentDescription = "خروج من وضع التلفزيون", tint = palette.gold)
                }
                TvChip(if (state.settings.night) "نهاري" else "ليلي", palette, onNight)
                TvChip(if (state.settings.showClock) "الساعة" else "الساعة", palette, onClockToggle, active = state.settings.showClock)
            }

            // تشغيل / سابق / تالي
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(onClick = onPrevious, modifier = Modifier.testTag("tv_prev")) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "الآية السابقة", tint = palette.text, modifier = Modifier.size(30.dp))
                }
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(palette.gold)
                        .clickable { onPlayPause() }
                        .testTag("tv_play_pause"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.playback.playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (state.playback.playing) "إيقاف مؤقت" else "تشغيل",
                        tint = Color(0xFF20160A),
                        modifier = Modifier.size(32.dp)
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.testTag("tv_next")) {
                    Icon(Icons.Default.SkipNext, contentDescription = "الآية التالية", tint = palette.text, modifier = Modifier.size(30.dp))
                }
            }

            // نمط العرض + الخلفية
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                TvChip(if (state.settings.mode == TvDisplayMode.SINGLE) "عدة آيات" else "آية واحدة", palette, onMode)
                TvChip("الخلفية", palette, onBackground)
                TvChip("نزّل السورة", palette, onDownloadSurah)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
            Text("أ−", color = palette.text.copy(alpha = 0.8f), fontSize = 13.sp, modifier = Modifier.clickable { onFontScale(state.settings.fontScale - 0.1f) })
            Text("أ+", color = palette.text.copy(alpha = 0.9f), fontSize = 17.sp, modifier = Modifier.clickable { onFontScale(state.settings.fontScale + 0.1f) })
        }
    }
}

@Composable
private fun TvChip(label: String, palette: TvPalette, onClick: () -> Unit, active: Boolean = false) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (active) palette.gold.copy(alpha = 0.22f) else palette.text.copy(alpha = 0.06f))
            .border(1.dp, palette.gold.copy(alpha = if (active) 0.5f else 0.2f), RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(label, color = palette.text.copy(alpha = 0.9f), fontSize = 11.sp)
    }
}

// ---------------------------------------------------------------- الخلفيات والزخارف

private data class TvPalette(
    val background: Brush,
    val gold: Color,
    val text: Color,
    val pattern: Color,
    val scrim: Color
)

private fun tvPalette(background: TvBackground, night: Boolean): TvPalette {
    val top: Color
    val bottom: Color
    val gold: Color
    val pattern: Color
    when (background) {
        // صورة المسجد: ألوانها كحلي/ذهبي زي القالب
        TvBackground.MOSQUE -> {
            top = Color(0xFF0B2A4A); bottom = Color(0xFF061626); gold = Color(0xFFE7C878); pattern = Color(0xFF1B3556)
        }
        TvBackground.NIGHT_GOLD -> {
            top = Color(0xFF0A1B33); bottom = Color(0xFF04101F); gold = Color(0xFFD9B45A); pattern = Color(0xFF1B3556)
        }
        TvBackground.EMERALD -> {
            top = Color(0xFF07281F); bottom = Color(0xFF03150F); gold = Color(0xFFD6BE6A); pattern = Color(0xFF12483A)
        }
        TvBackground.ROYAL -> {
            top = Color(0xFF1B1436); bottom = Color(0xFF0C0820); gold = Color(0xFFCBB27A); pattern = Color(0xFF2E2354)
        }
        TvBackground.SAND -> {
            top = Color(0xFF2A2016); bottom = Color(0xFF16100A); gold = Color(0xFFE0BE72); pattern = Color(0xFF43331F)
        }
        TvBackground.BLACK_GOLD -> {
            top = Color(0xFF0B0B0C); bottom = Color(0xFF000000); gold = Color(0xFFD9B45A); pattern = Color(0xFF1C1C1F)
        }
    }
    val text = if (night) Color(0xFFE9E2D2) else Color(0xFFF7F2E6)
    return TvPalette(
        background = Brush.verticalGradient(listOf(top, bottom)),
        gold = if (night) gold.copy(alpha = 0.78f) else gold,
        text = if (night) text.copy(alpha = 0.82f) else text,
        pattern = pattern.copy(alpha = if (night) 0.5f else 0.8f),
        scrim = Color(0xCC000000)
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
        // هالة ذهبية خفيفة في النص
        drawCircle(
            brush = Brush.radialGradient(
                listOf(palette.gold.copy(alpha = 0.07f), Color.Transparent),
                center = Offset(size.width / 2, size.height / 2),
                radius = size.minDimension * 0.7f
            ),
            radius = size.minDimension * 0.7f,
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

/** نجمة ثمانية إسلامية (مربعين متقاطعين) */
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
