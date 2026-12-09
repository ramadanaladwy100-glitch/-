package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldLight
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * بطاقة العد التنازلي لشهر رمضان، محسوبة من التقويم الهجري على الجهاز
 * (تقويم أم القرى/الحساب الفلكي) وتعمل دون إنترنت.
 */
@Composable
fun RamadanCountdownCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    val target = remember { nextRamadanStartMillis(now) }
    val diff = (target - now).coerceAtLeast(0)
    val totalSeconds = diff / 1000
    val days = totalSeconds / 86400
    val hours = (totalSeconds % 86400) / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    val gregDate = remember(target) {
        SimpleDateFormat("d MMMM yyyy", Locale("ar")).format(Date(target))
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable { onClick() } else Modifier
            )
            .testTag("ramadan_countdown_card"),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(EmeraldDark, EmeraldPrimary, EmeraldLight)))
                .padding(18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "🌙 العد التنازلي لشهر رمضان",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CountdownUnit(value = days, label = "يوم")
                    CountdownUnit(value = hours, label = "ساعة")
                    CountdownUnit(value = minutes, label = "دقيقة")
                    CountdownUnit(value = seconds, label = "ثانية")
                }

                Text(
                    text = "متوقع أن يبدأ رمضان يوم $gregDate",
                    style = MaterialTheme.typography.bodySmall.copy(color = GoldLight)
                )
                Text(
                    text = "دوس تفتح قسم رمضان: الإمساكية وورد الختمة",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, color = Color.White)
                )
                Text(
                    text = "قد يختلف الموعد يوماً حسب رؤية الهلال",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, color = Color.White.copy(alpha = 0.75f))
                )
            }
        }
    }
}

@Composable
private fun CountdownUnit(value: Long, label: String) {
    Column(
        modifier = Modifier
            .background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "$value",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = Color.White)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = GoldLight)
        )
    }
}

/** أول يوم من رمضان القادم بالتقويم الهجري (android.icu، متوفر من API 24) */
private fun nextRamadanStartMillis(nowMillis: Long): Long {
    val hijri = android.icu.util.IslamicCalendar()
    hijri.timeInMillis = nowMillis
    val currentYear = hijri.get(android.icu.util.IslamicCalendar.YEAR)

    for (year in currentYear..currentYear + 1) {
        val candidate = android.icu.util.IslamicCalendar()
        candidate.set(android.icu.util.IslamicCalendar.YEAR, year)
        // الشهر 8 (تسعة بالعد من صفر) هو رمضان في التقويم الهجري
        candidate.set(android.icu.util.IslamicCalendar.MONTH, 8)
        candidate.set(android.icu.util.IslamicCalendar.DAY_OF_MONTH, 1)
        candidate.set(android.icu.util.Calendar.HOUR_OF_DAY, 0)
        candidate.set(android.icu.util.Calendar.MINUTE, 0)
        candidate.set(android.icu.util.Calendar.SECOND, 0)
        candidate.set(android.icu.util.Calendar.MILLISECOND, 0)
        if (candidate.timeInMillis > nowMillis) {
            return candidate.timeInMillis
        }
    }
    return nowMillis
}
