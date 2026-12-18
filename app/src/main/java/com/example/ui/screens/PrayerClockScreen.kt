package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.more.HijriUtils
import com.example.data.more.MoreStore
import com.example.ui.clock.TarteeliClockDesign
import com.example.ui.viewmodel.TarteeliViewModel
import kotlinx.coroutines.delay
import java.util.Calendar

private val EmeraldDeep = Color(0xFF06231A)
private val GoldLight = Color(0xFFE9C86A)

/**
 * شاشة «ساعة الصلاة» بنفس تصميم الصورة اللي بعتها المستخدم:
 * نفس الرسم بالظبط، والقيم اللي جوّاه (الوقت والتاريخ والصلاة القادمة والمواقيت) بتتحدّث حية.
 * نفس الرسم المستخدم في الويدجت، فالنتيجة متطابقة في الاتنين.
 */
@Composable
fun PrayerClockScreen(
    viewModel: TarteeliViewModel,
    onClose: () -> Unit,
    onOpenSalawat: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val prayerData by viewModel.prayerTimes.collectAsState()
    val context = LocalContext.current
    var now by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Calendar.getInstance()
            delay(1000)
        }
    }

    val widthPx = with(LocalDensity.current) {
        LocalConfiguration.current.screenWidthDp.dp.toPx().toInt()
    }.coerceIn(320, 1400)

    val bitmap = remember(now, prayerData, widthPx) {
        val wanted = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
        val five = wanted.mapNotNull { name -> prayerData.allPrayers.firstOrNull { it.nameArabic == name } }
            .map { Triple(it.nameArabic, it.hour24, it.minute) }
        val next = TarteeliClockDesign.nextPrayer(five, now)
        val hijri = try {
            val h = HijriUtils.of(now)
            "${h.day} ${HijriUtils.MONTHS_AR[h.month]} ${h.year}هـ"
        } catch (_: Throwable) {
            ""
        }
        val model = TarteeliClockDesign.Model(
            hour24 = now.get(Calendar.HOUR_OF_DAY),
            minute = now.get(Calendar.MINUTE),
            second = now.get(Calendar.SECOND),
            gregorian = TarteeliClockDesign.gregorian(now),
            hijri = hijri,
            nextName = next?.first ?: "",
            countdown = TarteeliClockDesign.countdownText(next, now),
            times = five.map {
                TarteeliClockDesign.formatTime(it.second, it.third) to TarteeliClockDesign.amPm(it.second)
            },
            city = MoreStore.locationLabel(context)
        )
        TarteeliClockDesign.render(context, widthPx, model)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EmeraldDeep)
            .testTag("prayer_clock_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("clock_back")) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = GoldLight)
                }
                Text(
                    "ساعة الصلاة",
                    color = GoldLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Start
                )
            }

            val bmp = bitmap
            if (bmp != null) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val cardW = maxWidth
                    val cardH = cardW * (TarteeliClockDesign.H / TarteeliClockDesign.W)
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "ساعة الصلاة والمواقيت",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(cardH)
                            .testTag("clock_design"),
                        contentScale = ContentScale.FillWidth
                    )
                    // ميدالية الصلاة على النبي المرسومة في التصميم: مساحة دوس فوقها بالظبط،
                    // وبتبان وقت الضغط وبتفتح قسم «الصلاة على النبي».
                    val mLeft = cardW * (1136f / TarteeliClockDesign.W)
                    val mTop = cardH * (244f / TarteeliClockDesign.H)
                    val mSize = cardW * (316f / TarteeliClockDesign.W)
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    Box(
                        Modifier
                            .offset(x = mLeft, y = mTop)
                            .size(mSize)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (pressed) 0.18f else 0f))
                            .clickable(interactionSource = interaction, indication = null) { onOpenSalawat() }
                            .testTag("clock_medallion_tap")
                    )
                }
            } else {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(TarteeliClockDesign.W / TarteeliClockDesign.H)
                        .clip(CircleShape)
                )
            }

            Text(
                "الوقت والتاريخ والمواقيت بتتحدّث تلقائيًا. لو حابب تضيف الشكل ده على شاشة الموبايل، " +
                    "من شاشة الويدجت اختار «ساعة الصلاة».",
                fontSize = 12.sp,
                color = Color(0xFFBFD8C6),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            )
        }
    }
}
