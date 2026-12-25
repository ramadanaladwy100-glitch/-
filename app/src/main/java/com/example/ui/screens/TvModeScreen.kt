package com.example.ui.screens

import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Outline
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material.icons.filled.DateRange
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
            // تعتيم خفيف على الخلفية، وأغمق في الشريط الأوسط اللي فيه الآية (بعرض الشاشة)
            // — عشان القوس الفاتح يهدى والنص يبان من غير ما يبقى وراه مستطيل
            // الشاشة كلها غامقة (٥٥–٦٠٪): المسجد يفضل باين ومهدّى، والآية والساعة والشرايط تبان
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.00f to Color(0x99000B18),
                            0.45f to Color(0x8C000B18),
                            1.00f to Color(0xA6000B18)
                        )
                    )
            )
        } else {
            TvBackgroundArt(palette)
            TvCornerStars(palette)
        }

        // اخفاء شريط الأزرار لوحده بعد ٣ ثواني
        LaunchedEffect(state.controlsVisible) {
            if (state.controlsVisible) {
                kotlinx.coroutines.delay(3000)
                onToggleControls()
            }
        }

        // المساحة المحجوزة تحت لشريط الأزرار: ١١٠ عشان شريط الأزرار ما يغطيش شريط الشيخ
        Column(Modifier.fillMaxSize().padding(bottom = 110.dp)) {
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
                    .padding(horizontal = 14.dp, vertical = 2.dp),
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

        }


        // شريط الأزرار overlay: ظهوره ما بيغيّرش مكان أي عنصر في الشاشة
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
            .padding(start = 22.dp, end = 22.dp, top = 1.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // فوق شمال: لوجو ترتيلي — فوق يمين: شارة «وضع التلفزيون».
        // اتجاه الصف مثبّت LTR عشان المكان يفضل واحد على أي لغة جهاز.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TvLogo(palette)
                TvLiveBadge(palette)
            }
        }

        // شريط وسط: تاريخ ميلادي + ساعة في مدالية + هجري، بإطار ذهبي مدبب زي القالب
        if (state.settings.showClock) {
            TvClockBar(state, palette)
        }
    }
}

/** شريط التاريخ والهجري والساعة زي القالب: تاريخ شمال، ساعة في النص، هجري يمين */
@Composable
private fun TvClockBar(state: TvModeState, palette: TvPalette) {
    val shape = remember { CartoucheShape(12.dp) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xE60A1F38))
            .border(1.5.dp, palette.gold, shape)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // التاريخ الميلادي: التاريخ فوق واليوم تحته
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        tint = palette.gold,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = state.gregorianDate,
                        color = palette.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 15.sp,
                        maxLines = 2,
                        modifier = Modifier.testTag("tv_date_line")
                    )
                }
                // الساعة في مدالية ذهبية
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xCC081A2E))
                        .border(1.5.dp, palette.gold, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = state.clock,
                        color = palette.gold,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.testTag("tv_clock")
                    )
                }
                // التاريخ الهجري
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(18.dp)) {
                        drawEightStar(
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.minDimension / 2f,
                            color = palette.gold,
                            filled = false
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = state.hijriDate,
                        color = palette.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.testTag("tv_hijri_line")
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
        shape = RoundedCornerShape(50),
        color = Color(0xCC081A2E),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, palette.gold),
        modifier = Modifier.testTag("tv_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Tv,
                contentDescription = null,
                tint = palette.gold,
                modifier = Modifier.size(18.dp)
            )
            Text("وضع التلفزيون", color = palette.gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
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
            .padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 4.dp)
            .testTag("tv_footer")
    ) {
        val barShape = remember { CartoucheShape(14.dp) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(barShape)
                .background(Color(0xE60A1F38))
                .border(1.5.dp, palette.gold, barShape)
        ) {
            // نفس ترتيب القالب: الجزء والصفحة شمال — السورة في النص — القارئ يمين
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("الجزء", color = palette.gold.copy(alpha = 0.8f), fontSize = 10.sp)
                            Text(
                                text = arabicNumber(state.juz),
                                color = palette.text,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        // رقم الصفحة بس لما يكون معروف: رقم غلط أسوأ من مفيش رقم
                        if (state.page > 0) {
                            Spacer(Modifier.width(10.dp))
                            Box(
                                Modifier
                                    .width(1.dp)
                                    .height(24.dp)
                                    .background(palette.gold.copy(alpha = 0.35f))
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("الصفحة", color = palette.gold.copy(alpha = 0.8f), fontSize = 10.sp)
                                Text(
                                    text = arabicNumber(state.page),
                                    color = palette.text,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("tv_page")
                                )
                            }
                        }
                    }

                    // السورة في إطار ذهبي مدبب في النص
                    val surahShape = remember { PointedShape(16.dp) }
                    Box(
                        modifier = Modifier
                            .clip(surahShape)
                            .background(Color(0xCC081A2E))
                            .border(1.5.dp, palette.gold, surahShape)
                            .padding(horizontal = 26.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "سُورَةُ ${state.surahName}",
                            color = palette.gold,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            modifier = Modifier.testTag("tv_surah_name")
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("القارئ", color = palette.gold.copy(alpha = 0.8f), fontSize = 10.sp)
                            Text(
                                text = state.reciterName,
                                color = palette.text,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.width(7.dp))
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

        Spacer(Modifier.height(6.dp))
        // شريط التقدم رفيع تحت خالص، بلمعة ذهبية ونقطة مضيئة على رأس التقدم
        val fraction = if (state.totalAyahs > 0) {
            (state.ayahNumber.toFloat() / state.totalAyahs).coerceIn(0f, 1f)
        } else 0f
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.gold.copy(alpha = 0.18f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                palette.gold.copy(alpha = 0.55f),
                                palette.gold,
                                Color.White.copy(alpha = 0.95f)
                            )
                        )
                    )
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(9.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(Color.White, palette.gold.copy(alpha = 0.0f))
                            ),
                            CircleShape
                        )
                )
            }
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
        // سكاف مرسوم على مساحة أكبر من مساحة الآية: أغمق نقطة تحت النص بالظبط،
        // والتدرّج بيخلص بره الحدود فمفيش أي حرف مستطيل باين (أفقي أو رأسي).
        // سكاف خفيف (٢٥–٣٠٪) فوق تعتيم الخلفية — بيدي فصل بسيط للنص من غير أي حدود
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color(0x00000B18),
                        0.28f to Color(0x3D000B18),
                        0.50f to Color(0x4D000B18),
                        0.72f to Color(0x3D000B18),
                        1.00f to Color(0x00000B18)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 2.dp),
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
        val base = if (state.settings.mode == TvDisplayMode.SINGLE) 56f else 30f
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
                style = TextStyle(shadow = androidx.compose.ui.graphics.Shadow(color = Color(0xE6000000), offset = Offset(0f, 1f), blurRadius = 18f)),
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
                    style = TextStyle(shadow = androidx.compose.ui.graphics.Shadow(color = Color(0xE6000000), offset = Offset(0f, 1f), blurRadius = 18f)),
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
                        color = palette.text.copy(alpha = (0.92f - i * 0.10f).coerceAtLeast(0.62f)),
                        fontFamily = KfgqpcHafsFont,
                        style = TextStyle(shadow = androidx.compose.ui.graphics.Shadow(color = Color(0xE6000000), offset = Offset(0f, 1f), blurRadius = 18f)),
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
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            // شريط داكن ورا الأزرار عشان تبان على السجاد/الصورة
            .background(Color(0xF2000B18))
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("tv_controls")
    ) {
        val compact = maxWidth < 560.dp
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (compact) {
                // شاشة ضيقة (رأسي): أزرار التشغيل في سطر، والباقي في سطرين — مفيش أي زر بيتقص
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    IconButton(onClick = onExit, modifier = Modifier.testTag("tv_exit")) {
                        Icon(Icons.Default.Close, contentDescription = "خروج من وضع التلفزيون", tint = palette.gold)
                    }
                    Spacer(Modifier.width(6.dp))
                    IconButton(onClick = onPrevious, modifier = Modifier.testTag("tv_prev")) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "الآية السابقة", tint = palette.text, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.width(6.dp))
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
                            tint = Color(0xFF20160A),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    IconButton(onClick = onNext, modifier = Modifier.testTag("tv_next")) {
                        Icon(Icons.Default.SkipNext, contentDescription = "الآية التالية", tint = palette.text, modifier = Modifier.size(30.dp))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    TvChip(if (state.settings.night) "نهاري" else "ليلي", palette, onNight)
                    Spacer(Modifier.width(4.dp))
                    TvChip("الساعة", palette, onClockToggle, active = state.settings.showClock)
                    Spacer(Modifier.width(4.dp))
                    TvChip(if (state.settings.mode == TvDisplayMode.SINGLE) "عدة آيات" else "آية واحدة", palette, onMode)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    TvChip("الخلفية", palette, onBackground)
                    Spacer(Modifier.width(4.dp))
                    TvChip("نزّل السورة", palette, onDownloadSurah)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // أزرار جانبية: خروج / ليلي / الساعة
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = onExit, modifier = Modifier.testTag("tv_exit")) {
                            Icon(Icons.Default.Close, contentDescription = "خروج من وضع التلفزيون", tint = palette.gold)
                        }
                        TvChip(if (state.settings.night) "نهاري" else "ليلي", palette, onNight)
                        TvChip("الساعة", palette, onClockToggle, active = state.settings.showClock)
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

// ---------------------------------------------------------------- أشكال القالب

/** مستطيل مدبب الأركان (شامفِر) زي شرايط القالب الذهبية */
private class CartoucheShape(private val notch: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val n = with(density) { notch.toPx() }.coerceAtMost(minOf(size.width, size.height) / 3f)
        val path = Path().apply {
            moveTo(n, 0f)
            lineTo(size.width - n, 0f)
            lineTo(size.width, n)
            lineTo(size.width, size.height - n)
            lineTo(size.width - n, size.height)
            lineTo(n, size.height)
            lineTo(0f, size.height - n)
            lineTo(0f, n)
            close()
        }
        return Outline.Generic(path)
    }
}

/** شكل مدبب الطرفين زي إطار اسم السورة في القالب */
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
