package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.more.KhatmaPlan
import com.example.data.more.MoreStore
import com.example.data.ramadan.CannonPlayerService
import com.example.data.ramadan.RamadanCalc
import com.example.data.ramadan.RamadanPrefs
import com.example.data.ramadan.RamadanReminders
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.viewmodel.TarteeliViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * قسم رمضان: عدّاد الأيام، الإمساكية الكاملة، دعاء الإفطار، وورد الختمة اليومي.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RamadanScreen(viewModel: TarteeliViewModel, onBack: () -> Unit) {
    val settings by viewModel.prayerSettings.collectAsState()
    val khatmat by viewModel.khatmat.collectAsState()
    val ctx = LocalContext.current

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    val ramadanYear = remember { RamadanCalc.currentOrNextYear() }
    val dayOfRamadan = RamadanCalc.dayOfRamadan(now)
    val days = remember(settings, ramadanYear) { RamadanCalc.timetable(settings, ramadanYear) }
    val todayRow = dayOfRamadan?.let { d -> days.getOrNull(d - 1) }
    val hijriToday = remember(now / 60_000) { RamadanCalc.hijri(now) }

    Column(Modifier.fillMaxSize().testTag("ramadan_screen")) {
        TopAppBar(
            title = { Text("صائمون", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp, 8.dp, 16.dp, 90.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---------- العدّاد ----------
            Card(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().testTag("ramadan_hero"),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(EmeraldDark, EmeraldPrimary, EmeraldLight)))
                        .padding(18.dp)
                ) {
                    if (dayOfRamadan == null) {
                        val left = RamadanCalc.millisToRamadan(now)
                        val startDate = remember(ramadanYear) {
                            RamadanCalc.ar(
                                SimpleDateFormat("d MMMM yyyy", Locale("ar"))
                                    .format(Date(RamadanCalc.ramadanStart(ramadanYear)))
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("🌙 باقي لرمضان", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            val total = left / 1000
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CountBox(total / 86400, "يوم")
                                CountBox((total % 86400) / 3600, "ساعة")
                                CountBox((total % 3600) / 60, "دقيقة")
                                CountBox(total % 60, "ثانية")
                            }
                            Text("متوقع يبدأ $startDate", color = GoldLight, fontSize = 13.sp)
                            Text(
                                "الموعد بيتحدد برؤية الهلال، وممكن يفرق يوم",
                                color = Color.White.copy(alpha = 0.75f), fontSize = 10.sp
                            )
                        }
                    } else {
                        val minutesNow = CalendarNow.minutesOfDay()
                        val imsakNow = todayRow?.imsakMinutes ?: 0
                        val iftarNow = todayRow?.maghribMinutes ?: 0
                        val toIftar = minutesNow < iftarNow
                        val targetMinutes = if (toIftar) iftarNow else (days.getOrNull(dayOfRamadan)?.imsakMinutes ?: imsakNow)
                        val label = if (toIftar) "باقي للإفطار" else "باقي للسحور"
                        val targetTime = if (toIftar) todayRow?.maghrib ?: "" else days.getOrNull(dayOfRamadan)?.imsak ?: ""
                        val leftMillis = ((targetMinutes - minutesNow).let { if (it < 0) it + 24 * 60 else it }) * 60_000L -
                            ((now / 1000) % 60) * 1000L
                        val frac = if (toIftar) {
                            RamadanCalc.fractionBetween(
                                minutesNow.toLong(), imsakNow.toLong(), iftarNow.toLong()
                            )
                        } else {
                            RamadanCalc.fractionBetween(
                                minutesNow.toLong(), iftarNow.toLong(), 24 * 60L + imsakNow
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "اليوم ${RamadanCalc.ar(dayOfRamadan)} من رمضان",
                                color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${RamadanCalc.ar(hijriToday.third)} رمضان ${RamadanCalc.ar(hijriToday.first)} هـ · ${settings.cityArabic}",
                                color = GoldLight, fontSize = 12.sp
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                            Text(
                                RamadanCalc.humanLeft(leftMillis.coerceAtLeast(0)),
                                color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold
                            )
                            Text("$label · $targetTime", color = GoldLight, fontSize = 12.sp)
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier.fillMaxWidth().height(8.dp).testTag("ramadan_progress"),
                                color = GoldAccent,
                                trackColor = Color.White.copy(alpha = 0.22f)
                            )
                        }
                    }
                }
            }

            // ---------- مواقيت النهاردة ----------
            if (todayRow != null) {
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("مواقيت النهاردة", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = EmeraldPrimary)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TodayTime("الإمساك", todayRow.imsak)
                            TodayTime("الفجر", todayRow.fajr)
                            TodayTime("الإفطار", todayRow.maghrib)
                            TodayTime("العشاء", todayRow.isha)
                        }
                    }
                }
            }

            // ---------- تنبيهات رمضان ----------
            var iftarOn by remember { mutableStateOf(RamadanPrefs.iftarOn(ctx)) }
            var iftarBefore by remember { mutableIntStateOf(RamadanPrefs.iftarBefore(ctx)) }
            var suhoorOn by remember { mutableStateOf(RamadanPrefs.suhoorOn(ctx)) }
            var suhoorBefore by remember { mutableIntStateOf(RamadanPrefs.suhoorBefore(ctx)) }
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().testTag("ramadan_reminders")
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("تنبيهات رمضان", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = EmeraldPrimary)
                    ReminderRow(
                        tag = "ramadan_iftar_reminder",
                        title = "تنبيه قبل الإفطار",
                        enabled = iftarOn,
                        minutes = iftarBefore,
                        onToggle = {
                            iftarOn = it
                            RamadanPrefs.setIftarOn(ctx, it)
                            RamadanReminders.reschedule(ctx)
                        },
                        onPick = {
                            iftarBefore = it
                            RamadanPrefs.setIftarBefore(ctx, it)
                            RamadanReminders.reschedule(ctx)
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ReminderRow(
                        tag = "ramadan_suhoor_reminder",
                        title = "تنبيه قبل السحور",
                        enabled = suhoorOn,
                        minutes = suhoorBefore,
                        onToggle = {
                            suhoorOn = it
                            RamadanPrefs.setSuhoorOn(ctx, it)
                            RamadanReminders.reschedule(ctx)
                        },
                        onPick = {
                            suhoorBefore = it
                            RamadanPrefs.setSuhoorBefore(ctx, it)
                            RamadanReminders.reschedule(ctx)
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    var cannonOn by remember { mutableStateOf(RamadanPrefs.cannonOn(ctx)) }
                    Row(
                        modifier = Modifier.fillMaxWidth().testTag("ramadan_cannon"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("مدفع الإفطار", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "بيضرب قبل المغرب بـ١٠ ثواني، وقبل الفجر بـ٢٠ دقيقة. الإعدادات اللي فوق زي ما هي.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = cannonOn,
                            onCheckedChange = {
                                cannonOn = it
                                RamadanPrefs.setCannonOn(ctx, it)
                                RamadanReminders.reschedule(ctx)
                            },
                            modifier = Modifier.testTag("ramadan_cannon_switch")
                        )
                    }
                    val previewing by CannonPlayerService.previewPlaying.collectAsState()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).testTag("ramadan_cannon_preview_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (previewing) "شغّال دلوقتي…" else "اسمع الصوت الأول",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (previewing) {
                                    CannonPlayerService.stop(ctx)
                                } else {
                                    CannonPlayerService.preview(ctx)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (previewing) MaterialTheme.colorScheme.error else EmeraldPrimary
                            ),
                            modifier = Modifier.testTag("ramadan_cannon_preview")
                        ) {
                            Text(if (previewing) "إيقاف" else "معاينة المدفع", fontSize = 12.sp, color = Color.White)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    var greetingOn by remember { mutableStateOf(RamadanPrefs.greetingOn(ctx)) }
                    Row(
                        modifier = Modifier.fillMaxWidth().testTag("ramadan_greeting"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("تهنئة رمضان", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "بتشتغل بعد مدفع الإفطار: «صومًا مقبولًا وإفطارًا شهيًّا»",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = greetingOn,
                            onCheckedChange = {
                                greetingOn = it
                                RamadanPrefs.setGreetingOn(ctx, it)
                            },
                            modifier = Modifier.testTag("ramadan_greeting_switch")
                        )
                    }
                }
            }

            // ---------- الإمساكية ----------
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().testTag("ramadan_imsakiya")
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "إمساكية رمضان ${RamadanCalc.ar(ramadanYear)} هـ",
                        fontWeight = FontWeight.Bold, fontSize = 15.sp, color = EmeraldPrimary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Text(
                        "الإمساك قبل الفجر بعشر دقايق · الإفطار هو المغرب",
                        fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        HeadCell("اليوم", 0.9f)
                        HeadCell("التاريخ", 1.5f)
                        HeadCell("الإمساك", 1.1f)
                        HeadCell("الفجر", 1.1f)
                        HeadCell("الإفطار", 1.1f)
                        HeadCell("العشاء", 1.1f)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    days.forEach { d ->
                        val isToday = d.day == dayOfRamadan
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isToday) EmeraldPrimary.copy(alpha = 0.10f) else Color.Transparent
                                )
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Cell(RamadanCalc.ar(d.day), 0.9f, bold = isToday)
                            Cell("${d.weekday} ${d.dateLabel}", 1.5f, bold = isToday)
                            Cell(d.imsak, 1.1f, bold = isToday)
                            Cell(d.fajr, 1.1f, bold = isToday)
                            Cell(d.maghrib, 1.1f, bold = isToday, color = EmeraldPrimary)
                            Cell(d.isha, 1.1f, bold = isToday)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }

            // ---------- دعاء الإفطار ----------
            DuaCard(
                tag = "ramadan_dua",
                title = "دعاء الإفطار",
                body = "ذَهَبَ الظَّمَأُ، وَابْتَلَّتِ الْعُرُوقُ، وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ",
                source = "رواه أبو داود وحسّنه الألباني"
            )
            DuaCard(
                tag = "ramadan_dua_crescent",
                title = "دعاء رؤية الهلال",
                body = "اللَّهُمَّ أَهِلَّهُ عَلَيْنَا بِالْأَمْنِ وَالْإِيمَانِ، وَالسَّلَامَةِ وَالْإِسْلَامِ، رَبِّي وَرَبُّكَ اللَّهُ",
                source = "رواه الترمذي"
            )
            DuaCard(
                tag = "ramadan_dua_qadr",
                title = "دعاء ليلة القدر",
                body = "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي",
                source = "رواه الترمذي عن عائشة رضي الله عنها"
            )

            // ---------- ورد الختمة اليومي ----------
            val active = khatmat.firstOrNull { !it.isCompleted } ?: khatmat.firstOrNull()
            var refresh by remember { mutableIntStateOf(0) }
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().testTag("ramadan_wird")
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ورد الختمة اليومي", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = EmeraldPrimary)
                    if (active == null) {
                        Text(
                            "ابدأ ختمة رمضان: جزء كل يوم، والمصحف هيتقسم عليك ٣٠ يوم بالتساوي.",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { viewModel.createKhatma("ختمة رمضان", 30) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ramadan_start_khatma"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) { Text("ابدأ ختمة رمضان (٣٠ يوم)", fontWeight = FontWeight.Bold) }
                    } else {
                        val done = remember(active.id, refresh, active.currentPagesRead) {
                            val stored = MoreStore.khatmaDoneDays(ctx, active.id)
                            if (stored.isEmpty() && active.currentPagesRead > 0) KhatmaPlan.daysCovered(active) else stored
                        }
                        val dayIdx = (0 until active.targetDays).firstOrNull { it !in done }
                        if (dayIdx == null) {
                            Text("خلصت الختمة كلها 🌿 تقبّل الله.", fontSize = 13.sp, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                        } else {
                            val pages = remember(active.id, dayIdx) { KhatmaPlan.dayPages(active.targetDays, dayIdx) }
                            val wird = remember(active.id, dayIdx) { KhatmaPlan.wird(active, dayIdx) }
                            Text(
                                "ورد اليوم: من صفحة ${RamadanCalc.ar(pages.first)} إلى ${RamadanCalc.ar(pages.last)}",
                                fontWeight = FontWeight.Bold, fontSize = 14.sp
                            )
                            if (wird != null) {
                                Text(
                                    "من سورة ${KhatmaPlan.surahName(wird.startSurah)} آية ${RamadanCalc.ar(wird.startAyah)} " +
                                        "إلى سورة ${KhatmaPlan.surahName(wird.endSurah)} آية ${RamadanCalc.ar(wird.endAyah)}",
                                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "خلصت ${RamadanCalc.ar(done.size)} من ${RamadanCalc.ar(active.targetDays)} يوم",
                                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    viewModel.completeKhatmaDay(active, dayIdx)
                                    refresh++
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ramadan_wird_done"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                            ) { Text("خلصت", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CountBox(value: Long, label: String) {
    Column(
        modifier = Modifier
            .background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(RamadanCalc.ar(value), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(label, color = GoldLight, fontSize = 10.sp)
    }
}

@Composable
private fun TodayTime(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
    }
}

@Composable
private fun RowScope.HeadCell(text: String, weight: Float) {
    Text(
        text,
        modifier = Modifier.weight(weight),
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun RowScope.Cell(text: String, weight: Float, bold: Boolean = false, color: Color = Color.Unspecified) {
    Text(
        text,
        modifier = Modifier.weight(weight),
        fontSize = if (weight > 1.2f) 10.sp else 12.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurface else color,
        textAlign = TextAlign.Center,
        maxLines = 1
    )
}

@Composable
private fun DuaCard(tag: String, title: String, body: String, source: String) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().testTag(tag)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = EmeraldPrimary)
            Text(
                "«$body»",
                fontSize = 15.sp,
                lineHeight = 26.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(source, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** دقيقة اليوم الحالية من الساعة المحلية. */
private object CalendarNow {
    fun minutesOfDay(): Int {
        val c = java.util.Calendar.getInstance()
        return c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE)
    }
}

@Composable
private fun ReminderRow(
    tag: String,
    title: String,
    enabled: Boolean,
    minutes: Int,
    onToggle: (Boolean) -> Unit,
    onPick: (Int) -> Unit
) {
    Column(Modifier.fillMaxWidth().testTag(tag), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (enabled) "قبل الموعد بـ ${RamadanCalc.ar(minutes)} دقيقة" else "مقفول",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = enabled, onCheckedChange = onToggle)
        }
        if (enabled) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                listOf(5, 10, 15, 20, 30, 45, 60).forEach { m ->
                    FilterChip(
                        selected = minutes == m,
                        onClick = { onPick(m) },
                        label = { Text(RamadanCalc.ar(m), fontSize = 11.sp) },
                        modifier = Modifier.testTag(tag + "_" + m)
                    )
                }
            }
        }
    }
}
