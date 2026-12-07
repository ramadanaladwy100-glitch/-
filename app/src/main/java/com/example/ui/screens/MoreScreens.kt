@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.more.MoreStore
import com.example.data.more.ReminderScheduler
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.AppNavTab
import com.example.ui.viewmodel.TarteeliViewModel
import kotlinx.coroutines.launch
import java.util.Calendar

enum class MoreSub(val title: String, val subtitle: String, val icon: ImageVector) {
    PRAYER_TRACKER("متابعة الصلاة", "علّم صلواتك وشوف إحصائية الأسبوع", Icons.Default.CheckCircle),
    WIRD("الورد والختمة", "وردك اليومي وتقدمك في الختمة", Icons.Default.MenuBook),
    FASTING("تذكير الصيام", "الاثنين والخميس والأيام البيض", Icons.Default.NightsStay),
    DUAS("أدعية وأذكار الصلاة والنوم", "بعد الصلاة وقبل النوم", Icons.Default.Favorite),
    HIFZ("حفظ القرآن", "كرر الآية وتابع حفظك", Icons.Default.School),
    WIDGET("ويدجت مواقيت الصلاة", "أضفه على الشاشة الرئيسية", Icons.Default.Widgets),
    TASBEEH("السبحة", "عداد التسبيح", Icons.Default.RadioButtonChecked),
    CALENDAR("التقويم الهجري", "الأشهر والأيام", Icons.Default.CalendarMonth),
    RECITERS("كل القراء", "بحث واستماع وتحميل", Icons.Default.Search),
    RECORDER("مسجل الصوت", "سجّل تلاوتك، ظبّط الصدى، واحفظها على تليفونك", Icons.Default.Mic),
    DOWNLOADS("التنزيلات", "السور المحمّلة لكل القرّاء (بدون إنترنت)", Icons.Default.Download),
    RADIO("الإذاعات", "إذاعات القرآن الكريم (بث مباشر)", Icons.Default.Radio),
    SALAWAT("الصلاة على النبي", "تذكير دوري بتسجيلات صوتية", Icons.Default.Favorite),
    HADITH_PDF("كتب الحديث PDF", "البخاري ومسلم والأربعون النووية", Icons.Default.MenuBook),
    TOOLS("أدوات القارئ", "المؤقت والنسخ الاحتياطي وحجم الخط", Icons.Default.SettingsBackupRestore),
    LIBRARY("المكتبة", "كتب إسلامية مجانية بمصادرها وترخيصها", Icons.Default.MenuBook),
    LECTURES("محاضرات وخطب", "روابط للمصادر الرسمية للمشايخ", Icons.Default.Headphones)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreHubScreen(viewModel: TarteeliViewModel, onOpen: (MoreSub) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("المزيد", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )
        androidx.compose.foundation.lazy.LazyColumn(contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 90.dp)) {
            item { FeatureGrid(viewModel, onOpen) }
        }
    }
}

@Composable
private fun SectionLabel(t: String) {
    Text(t, style = MaterialTheme.typography.labelLarge, color = GoldAccent, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun HubRow(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(EmeraldPrimary.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronLeft, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubScaffold(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp, 8.dp, 16.dp, 90.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

// ---------------- Prayer tracker ----------------
@Composable
fun PrayerTrackerScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val days = (0..6).map { MoreStore.dayKey(it) }
    val masks = days.map { MoreStore.prayerMask(ctx, it) }.also { tick.let { _ -> } }
    val total = masks.sumOf { MoreStore.countBits(it) }
    SubScaffold("متابعة الصلاة", onBack) {
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = EmeraldPrimary)) {
            Column(Modifier.padding(16.dp)) {
                Text("هذا الأسبوع", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                Text("$total من 35 صلاة", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(progress = { total / 35f }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), color = GoldAccent, trackColor = Color.White.copy(alpha = 0.25f))
                Text("أيام متتالية بكل الصلوات: ${MoreStore.fullDaysStreak(ctx)}", color = Color.White, fontSize = 13.sp)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1.4f))
            MoreStore.PRAYERS.forEach { Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        }
        days.forEachIndexed { i, key ->
            val label = when (i) { 0 -> "اليوم"; 1 -> "أمس"; else -> key.substring(5) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1.4f), fontSize = 13.sp)
                for (pi in 0..4) {
                    val on = (masks[i] shr pi) and 1 == 1
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        IconToggleButton(checked = on, onCheckedChange = { MoreStore.togglePrayer(ctx, key, pi); tick++ }) {
                            Icon(if (on) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked, null, tint = if (on) EmeraldPrimary else MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }
        Text("اضغط على الدائرة لتعليم الصلاة. تقدر تعدّل الأيام السابقة كمان.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---------------- Wird & khatma ----------------
@Composable
fun WirdScreen(viewModel: TarteeliViewModel, onBack: () -> Unit) {
    val stats by viewModel.userStats.collectAsState()
    val khatmat by viewModel.khatmat.collectAsState()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val target = stats?.dailyWirdTargetPages ?: 10
    val today = stats?.todayWirdPagesRead ?: 0
    val remindOn = remember { mutableStateOf(MoreStore.remEnabled(ctx, MoreStore.K_WIRD)) }
    // قارئ المصحف جوّه الختمة نفسها
    var readerKhatma by remember { mutableStateOf<com.example.data.local.KhatmaEntity?>(null) }
    var readerPage by remember { mutableStateOf(1) }
    var readerMaxPage by remember { mutableStateOf(0) }
    // نافذة بدء ختمة جديدة
    var showNewKhatma by remember { mutableStateOf(false) }
    SubScaffold("الورد والختمة", onBack) {
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = EmeraldPrimary)) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ورد اليوم", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                Text("$today / $target صفحة", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(progress = { (today / target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), color = GoldAccent, trackColor = Color.White.copy(alpha = 0.25f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { scope.launch { viewModel.quranRepo.incrementWirdPage(-1) } }) { Text("-1") }
                    Button(onClick = { scope.launch { viewModel.quranRepo.incrementWirdPage(1) } }, colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)) { Text("قرأت صفحة") }
                    FilledTonalButton(onClick = { scope.launch { viewModel.quranRepo.incrementWirdPage(5) } }) { Text("+5") }
                }
            }
        }
        Text("عدد الصفحات يوميًا", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(2, 4, 5, 10, 20).forEach { n ->
                FilterChip(selected = target == n, onClick = { scope.launch { viewModel.quranRepo.setDailyWirdTarget(n) } }, label = { Text("$n") })
            }
        }
        val days = (604 + target - 1) / target.coerceAtLeast(1)
        Text("بهذا الورد تختم القرآن في حوالي $days يومًا.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ReminderRow("ذكّرني بالورد", MoreStore.K_WIRD, remindOn)

        Text("الختمات", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        Button(
            onClick = { showNewKhatma = true },
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("khatma_new_btn"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("ابدأ ختمة جديدة", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        if (khatmat.isEmpty()) {
            Text("لسه مفيش ختمة. دوس الزرار اللي فوق واختار عدد الأيام.", fontSize = 13.sp)
        }
        khatmat.forEach { k ->
            Card(shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text(k.title, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(progress = { (k.currentPagesRead / k.totalPages.toFloat()).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), color = MaterialTheme.colorScheme.primary)
                    Text("${k.currentPagesRead} من ${k.totalPages} صفحة، الهدف ${k.targetDays} يوم", fontSize = 12.sp)
                    if (!k.isCompleted) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                            OutlinedButton(onClick = { viewModel.updateKhatmaPages(k, (k.currentPagesRead + 1).coerceAtMost(k.totalPages)) }) { Text("+1 صفحة") }
                            OutlinedButton(onClick = { viewModel.updateKhatmaPages(k, (k.currentPagesRead + 5).coerceAtMost(k.totalPages)) }) { Text("+5") }
                            OutlinedButton(onClick = { viewModel.updateKhatmaPages(k, (k.currentPagesRead - 1).coerceAtLeast(0)) }) { Text("-1") }
                        }

                        // خطة يوم بيوم: كل يوم وورده، والضغط عليه يفتح المصحف على أول صفحة فيه
                        val perDay = ((k.totalPages + k.targetDays - 1) / k.targetDays.coerceAtLeast(1)).coerceAtLeast(1)
                        Text(
                            "ورد كل يوم: $perDay صفحة",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                        val fmt = java.text.SimpleDateFormat("d MMM", java.util.Locale("ar"))
                        (1..k.targetDays).forEach { d ->
                            val startPage = ((d - 1) * perDay + 1).coerceIn(1, k.totalPages)
                            val endPage = (d * perDay).coerceIn(startPage, k.totalPages)
                            val done = k.currentPagesRead >= endPage
                            val isToday = !done && k.currentPagesRead >= startPage - 1
                            val date = fmt.format(java.util.Date(k.startDate + (d - 1) * 86_400_000L))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        readerKhatma = k
                                        readerPage = startPage
                                        readerMaxPage = k.currentPagesRead
                                    }
                                    .padding(vertical = 5.dp, horizontal = 4.dp)
                                    .testTag("khatma_day_${k.id}_$d"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (done) "✓" else if (isToday) "●" else "○",
                                    color = if (done) EmeraldPrimary else if (isToday) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = " اليوم $d · $date",
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f),
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    text = "صفحة $startPage–$endPage",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!done) TextButton(onClick = { viewModel.updateKhatmaPages(k, endPage) }) {
                                    Text("خلصت", fontSize = 11.sp)
                                }
                            }
                        }
                    } else Text("ختمة مكتملة، بارك الله فيك", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // نافذة بدء ختمة جديدة: أي عدد أيام من ١ وطالع
    if (showNewKhatma) {
        var newDays by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewKhatma = false },
            title = { Text("ختمة جديدة", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("في كام يوم عايز تختم القرآن؟", fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 3, 5, 7, 10, 15, 30).forEach { d ->
                            FilterChip(
                                selected = newDays == "$d",
                                onClick = { newDays = "$d" },
                                label = { Text("$d", fontSize = 12.sp) },
                                modifier = Modifier.testTag("khatma_new_$d")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newDays,
                        onValueChange = { v -> newDays = v.filter { it.isDigit() }.take(3) },
                        label = { Text("أو اكتب عدد الأيام (١ أو أكتر)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("khatma_days_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Text(
                        "الورد اليومي بيتحسب لوحده، وتقدر تفتح المصحف من جوه الختمة والتقدم بيتسجل تلقائي.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val d = newDays.toIntOrNull() ?: 0
                        if (d >= 1) {
                            viewModel.createKhatma("ختمة ${khatmat.size + 1}", d)
                            newDays = ""
                            showNewKhatma = false
                        }
                    },
                    modifier = Modifier.testTag("khatma_start_btn")
                ) { Text("ابدأ الختمة") }
            },
            dismissButton = {
                TextButton(onClick = { showNewKhatma = false }) { Text("إلغاء") }
            }
        )
    }

    // قارئ المصحف: بيفتح جوّه الختمة، وكل صفحة بتتحسب لوحدها في تقدم الختمة
    val rk = readerKhatma
    if (rk != null) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { readerKhatma = null },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .testTag("khatma_reader")
            ) {
                com.example.ui.components.MushafPdfViewer(
                    manager = viewModel.mushafManager,
                    modifier = Modifier.fillMaxSize(),
                    jumpToPage = readerPage,
                    onPageChange = { page ->
                        if (page > readerMaxPage) {
                            readerMaxPage = page
                            viewModel.updateKhatmaPages(rk, page)
                        }
                    }
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                        .clickable { readerKhatma = null }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("khatma_reader_close"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إغلاق الختمة", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Text(
                    text = "بتتحسب لوحدها: ${readerMaxPage} من ${rk.totalPages} صفحة",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

// ---------------- reminders row ----------------
@Composable
fun ReminderRow(label: String, kind: String, state: MutableState<Boolean>) {
    val ctx = LocalContext.current
    var h by remember { mutableIntStateOf(MoreStore.remHour(ctx, kind)) }
    var m by remember { mutableIntStateOf(MoreStore.remMinute(ctx, kind)) }
    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                TextButton(onClick = {
                    TimePickerDialog(ctx, { _, hh, mm ->
                        MoreStore.setRemTime(ctx, kind, hh, mm); h = hh; m = mm
                        ReminderScheduler.rescheduleAll(ctx)
                    }, h, m, false).show()
                }, contentPadding = PaddingValues(0.dp)) {
                    Text("الوقت: " + String.format("%02d:%02d", h, m), fontSize = 13.sp)
                }
            }
            Switch(checked = state.value, onCheckedChange = {
                state.value = it
                MoreStore.setRemEnabled(ctx, kind, it)
                ReminderScheduler.rescheduleAll(ctx)
            })
        }
    }
}

// ---------------- Fasting ----------------
@Composable
fun FastingScreen(onBack: () -> Unit) {
    val ctxF = LocalContext.current
    val on = remember { mutableStateOf(MoreStore.remEnabled(ctxF, MoreStore.K_FASTING)) }
    val up = remember {
        val l = ArrayList<Pair<String, String>>()
        val c = Calendar.getInstance()
        val names = mapOf(Calendar.MONDAY to "الاثنين", Calendar.THURSDAY to "الخميس")
        for (i in 0..20) {
            val why = ReminderScheduler.fastingReasonFor(c)
            if (why != null && l.size < 6) {
                val dn = when (c.get(Calendar.DAY_OF_WEEK)) { Calendar.SATURDAY -> "السبت"; Calendar.SUNDAY -> "الأحد"; Calendar.MONDAY -> "الاثنين"; Calendar.TUESDAY -> "الثلاثاء"; Calendar.WEDNESDAY -> "الأربعاء"; Calendar.THURSDAY -> "الخميس"; else -> "الجمعة" }
                l.add("$dn ${c.get(Calendar.DAY_OF_MONTH)}/${c.get(Calendar.MONTH) + 1}" to why)
            }
            c.add(Calendar.DAY_OF_YEAR, 1)
        }
        names.size
        l
    }
    SubScaffold("تذكير الصيام", onBack) {
        Text("ينبهك التطبيق بالليل قبل يوم صيام مستحب: الاثنين والخميس، والأيام البيض (13 و14 و15 من الشهر الهجري).", fontSize = 13.sp)
        ReminderRow("تنبيه الليلة قبل يوم الصيام", MoreStore.K_FASTING, on)
        Text("الأيام القادمة", fontWeight = FontWeight.Bold)
        up.forEach { (d, why) ->
            Card(shape = RoundedCornerShape(12.dp)) {
                Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(d, fontWeight = FontWeight.Bold)
                    Text(why, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        Text("التاريخ الهجري محسوب بالتقويم الفلكي وقد يختلف يومًا عن رؤية الهلال في بلدك.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---------------- Duas ----------------
private val AFTER_PRAYER = listOf(
    "أستغفر الله (ثلاثًا) ثم: اللهم أنت السلام ومنك السلام، تباركت يا ذا الجلال والإكرام." to "بعد السلام من كل صلاة",
    "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير. اللهم لا مانع لما أعطيت، ولا معطي لما منعت، ولا ينفع ذا الجد منك الجد." to "بعد كل صلاة",
    "سبحان الله (33)، الحمد لله (33)، الله أكبر (33)، ثم: لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير." to "التسبيح بعد الصلاة",
    "قراءة آية الكرسي: ﴿اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ...﴾ [البقرة: 255]" to "بعد كل صلاة مكتوبة",
    "اللهم أعنّي على ذكرك وشكرك وحسن عبادتك." to "دعاء بعد الصلاة"
)
private val BEFORE_SLEEP = listOf(
    "باسمك اللهم أموت وأحيا." to "عند وضع الجنب على الفراش",
    "قراءة آية الكرسي قبل النوم، فلا يزال عليك من الله حافظ ولا يقربك شيطان حتى تصبح." to "قبل النوم",
    "قراءة سور الإخلاص والفلق والناس ثلاث مرات، تنفث في كفيك وتمسح بهما ما استطعت من جسدك." to "قبل النوم",
    "سبحان الله (33)، الحمد لله (33)، الله أكبر (34)." to "قبل النوم",
    "اللهم قني عذابك يوم تبعث عبادك." to "عند النوم (ثلاث مرات)",
    "اللهم أسلمت نفسي إليك، وفوضت أمري إليك، ووجهت وجهي إليك، وألجأت ظهري إليك، رغبة ورهبة إليك، لا ملجأ ولا منجا منك إلا إليك، آمنت بكتابك الذي أنزلت وبنبيك الذي أرسلت." to "من أذكار النوم الثابتة"
)

@Composable
fun DuasScreen(onBack: () -> Unit) {
    val ctxD = LocalContext.current
    val on = remember { mutableStateOf(MoreStore.remEnabled(ctxD, MoreStore.K_SLEEP)) }
    var tab by remember { mutableIntStateOf(0) }
    SubScaffold("أدعية وأذكار", onBack) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("بعد الصلاة") })
            FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("قبل النوم") })
        }
        (if (tab == 0) AFTER_PRAYER else BEFORE_SLEEP).forEach { (t, w) ->
            Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f))) {
                Column(Modifier.padding(14.dp)) {
                    Text(w, fontSize = 12.sp, color = GoldAccent, fontWeight = FontWeight.Bold)
                    Text(t, fontSize = 17.sp, lineHeight = 30.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        if (tab == 1) ReminderRow("ذكّرني بأذكار النوم", MoreStore.K_SLEEP, on)
    }
}

// ---------------- Hifz ----------------
@Composable
fun HifzScreen(viewModel: TarteeliViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    // خطوات الحفظ بالترتيب: ٠ اختيار القارئ، ١ اختيار السورة، ٢ اختيار الآية، ٣ الحفظ
    var step by remember { mutableIntStateOf(0) }
    var reciter by remember { mutableStateOf(MoreStore.hifzReciter(ctx)) }
    var surah by remember { mutableIntStateOf(0) }
    var ayahIdx by remember { mutableIntStateOf(0) }
    var rangeEnd by remember { mutableIntStateOf(0) } // ٠ يعني آية واحدة
    var count by remember { mutableIntStateOf(0) }
    var target by remember { mutableIntStateOf(MoreStore.hifzRepeatTarget(ctx)) }
    var tick by remember { mutableIntStateOf(0) }
    val surahs = viewModel.quranRepo.getSurahList()

    if (step == 0) {
        SubScaffold("حفظ القرآن", onBack) {
            Text("١. اختار القارئ", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(
                "القارئ اللي تختاره هنا هو اللي هيقرأ لك في الحفظ كله.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val started = MoreStore.hifzSurahsStarted(ctx)
            if (started.isNotEmpty()) {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("تقدمك", fontWeight = FontWeight.Bold)
                        started.forEach { n ->
                            val s = surahs.first { it.number == n }
                            Text(
                                "${s.name}: ${MoreStore.hifzDone(ctx, n).size} من ${s.versesCount} آية",
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
            com.example.data.audio.AyahReciters.LIST.forEach { (folder, name) ->
                Card(
                    onClick = {
                        reciter = folder
                        MoreStore.setHifzReciter(ctx, folder)
                        step = 1
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("hifz_reciter_$folder")
                ) {
                    Row(
                        Modifier.padding(14.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(name, fontWeight = FontWeight.Bold)
                        if (folder == reciter) {
                            Icon(Icons.Default.CheckCircle, "مختار", tint = EmeraldPrimary)
                        }
                    }
                }
            }
        }
        return
    }

    if (step == 1) {
        SubScaffold("حفظ القرآن", { step = 0 }) {
            Text("٢. اختار السورة", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "القارئ: ${com.example.data.audio.AyahReciters.nameOf(reciter)}",
                    fontSize = 13.sp,
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { step = 0 }, modifier = Modifier.testTag("hifz_change_reciter")) { Text("تغيير") }
            }
            surahs.forEach { s ->
                Card(
                    onClick = {
                        surah = s.number
                        ayahIdx = (0 until s.versesCount).firstOrNull { (it + 1) !in MoreStore.hifzDone(ctx, s.number) } ?: 0
                        count = 0
                        rangeEnd = 0
                        step = 2
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("hifz_surah_${s.number}")
                ) {
                    Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${s.number}. ${s.name}", fontWeight = FontWeight.Bold)
                        Text("${s.versesCount} آية", fontSize = 12.sp)
                    }
                }
            }
        }
        return
    }

    val ayahs = remember(surah) { viewModel.quranRepo.getAyahsForSurah(surah) }
    val sInfo = surahs.first { it.number == surah }

    if (step == 2) {
        var fromText by remember { mutableStateOf("") }
        var toText by remember { mutableStateOf("") }
        SubScaffold("حفظ: ${sInfo.name}", { step = 1 }) {
            Text("٣. اختار الآية", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(
                "القارئ: ${com.example.data.audio.AyahReciters.nameOf(reciter)} • ${sInfo.name}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تحفظ مدى آيات؟", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = fromText,
                            onValueChange = { v -> fromText = v.filter { it.isDigit() }.take(3) },
                            label = { Text("من آية", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.width(110.dp).testTag("hifz_range_from"),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = toText,
                            onValueChange = { v -> toText = v.filter { it.isDigit() }.take(3) },
                            label = { Text("لآية", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.width(110.dp).testTag("hifz_range_to"),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Button(
                            onClick = {
                                val from = (fromText.toIntOrNull() ?: 1).coerceIn(1, sInfo.versesCount)
                                val to = (toText.toIntOrNull() ?: from).coerceIn(from, sInfo.versesCount)
                                ayahIdx = from - 1
                                rangeEnd = if (to > from) to else 0
                                count = 0
                                step = 3
                            },
                            modifier = Modifier.testTag("hifz_range_start")
                        ) { Text("ابدأ") }
                    }
                    Text(
                        "سيبه فاضي لو عايز آية واحدة.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text("أو اختار الآية من القائمة", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            val doneSet = MoreStore.hifzDone(ctx, surah)
            ayahs.forEach { ay ->
                Card(
                    onClick = {
                        ayahIdx = ay.numberInSurah - 1
                        rangeEnd = 0
                        count = 0
                        step = 3
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("hifz_ayah_${ay.numberInSurah}")
                ) {
                    Row(
                        Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${ay.numberInSurah}", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(
                            ay.text,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (ay.numberInSurah in doneSet) {
                            Icon(Icons.Default.CheckCircle, "محفوظة", tint = EmeraldPrimary)
                        }
                    }
                }
            }
        }
        return
    }

    // ---- خطوة الحفظ ----
    val a = ayahs.getOrNull(ayahIdx)
    val done = MoreStore.hifzDone(ctx, surah).also { tick.let { _ -> } }
    val localPath = viewModel.downloadedSurahPath(reciter, surah)
    val dlProgress = viewModel.surahDownloadProgress(reciter, surah)
    var listening by remember { mutableStateOf(false) }
    var listenError by remember { mutableStateOf(false) }
    var offlineRepeat by remember { mutableStateOf(false) }
    var offlineStart by remember { mutableLongStateOf(0L) }
    var offlineEnd by remember { mutableLongStateOf(0L) }
    val playback by viewModel.playbackState.collectAsState()
    val repeatPlayer = remember(surah) {
        com.example.data.audio.PageAyahPlayer(
            onAyah = { count = it + 1 },
            onFinished = { listening = false },
            onError = { listening = false; listenError = true },
            context = ctx,
            subtitle = "حفظ: ${sInfo.name}"
        )
    }
    DisposableEffect(Unit) { onDispose { repeatPlayer.stop() } }
    LaunchedEffect(ayahIdx) { repeatPlayer.stop(); listening = false; offlineRepeat = false }
    // التكرار من الملف المحمّل: بنلفّ على نفس الآية من غير نت
    LaunchedEffect(playback.currentPositionMs, playback.state, offlineRepeat, offlineEnd) {
        if (!offlineRepeat || offlineEnd <= 0) return@LaunchedEffect
        if (playback.state == com.example.data.model.PlayerState.PLAYING &&
            playback.currentPositionMs >= offlineEnd - 200
        ) {
            val next = count + 1
            if (next >= target) {
                count = target
                offlineRepeat = false
                listening = false
                viewModel.stopAudio()
            } else {
                count = next
                viewModel.audioManager.seekTo(offlineStart)
            }
        }
    }
    SubScaffold("حفظ: ${sInfo.name}", { step = 2 }) {
        Text("حفظت ${done.size} من ${ayahs.size} آية", fontSize = 13.sp)
        LinearProgressIndicator(
            progress = { done.size / ayahs.size.coerceAtLeast(1).toFloat() },
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary
        )
        if (a != null) {
            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f))) {
                Column(Modifier.padding(18.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("الآية ${a.numberInSurah}", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        a.text,
                        fontSize = 26.sp,
                        lineHeight = 46.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                    if (a.numberInSurah in done) {
                        Text("محفوظة", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    if (rangeEnd > 0) {
                        Text(
                            "المدى: من الآية ${a.numberInSurah} لآية $rangeEnd",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Text("عدد التكرار المطلوب", fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 20, 33).forEach { n ->
                    FilterChip(
                        selected = target == n,
                        onClick = { target = n; MoreStore.setHifzRepeatTarget(ctx, n) },
                        label = { Text("$n") }
                    )
                }
            }
            OutlinedButton(onClick = {
                if (listening) {
                    repeatPlayer.stop()
                    offlineRepeat = false
                    viewModel.stopAudio()
                    listening = false
                } else {
                    viewModel.stopAudio()
                    listening = true
                    listenError = false
                    count = 0
                    if (localPath != null) {
                        // السورة محمّلة على الجهاز: بنشغّل من الملف مباشرة، بدون نت
                        try {
                            val retr = android.media.MediaMetadataRetriever()
                            retr.setDataSource(localPath)
                            val dur = retr.extractMetadata(
                                android.media.MediaMetadataRetriever.METADATA_KEY_DURATION
                            )?.toLongOrNull() ?: 0L
                            retr.release()
                            if (dur > 0) {
                                val total = ayahs.sumOf { it.text.length }.coerceAtLeast(1)
                                val before = ayahs.take(ayahIdx).sumOf { it.text.length }
                                offlineStart = dur * before / total
                                offlineEnd = dur * (before + a.text.length) / total
                                offlineRepeat = true
                                viewModel.audioManager.playFile(
                                    localPath,
                                    "حفظ: ${sInfo.name}",
                                    "الآية ${a.numberInSurah} — من الملف المحمّل بدون نت",
                                    offlineStart
                                )
                            } else {
                                listening = false
                                listenError = true
                            }
                        } catch (_: Exception) {
                            listening = false
                            listenError = true
                        }
                    } else {
                        offlineRepeat = false
                        repeatPlayer.start(reciter, List(target) { surah to a.numberInSurah })
                    }
                }
            }, modifier = Modifier.fillMaxWidth().testTag("hifz_listen_btn")) {
                Text(if (listening) "إيقاف التكرار الصوتي" else "استمع للآية $target مرات")
            }
            Text(
                when {
                    listenError -> "تعذر الصوت. تأكد من الإنترنت."
                    localPath != null -> "بيشتغل من السورة المحمّلة على تليفونك، بدون إنترنت."
                    dlProgress != null -> "بيتنزّل ${(dlProgress * 100).toInt()}%..."
                    else -> "التكرار الصوتي بقارئك المختار، ويحتاج إنترنت. حمّل السورة عشان تشتغل بدون نت."
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (localPath == null && dlProgress == null) {
                OutlinedButton(
                    onClick = { viewModel.downloadSurahForAyahFolder(reciter, surah) },
                    modifier = Modifier.fillMaxWidth().testTag("hifz_download_surah")
                ) { Text("حمّل السورة للاستماع بدون نت") }
            }
            Button(
                onClick = { count++ },
                modifier = Modifier.fillMaxWidth().height(56.dp).testTag("hifz_repeat_btn")
            ) {
                Text("كررت الآية: $count / $target", fontSize = 16.sp)
            }
            if (count >= target) {
                Button(onClick = {
                    MoreStore.setHifzAyah(ctx, surah, a.numberInSurah, true)
                    tick++
                    count = 0
                    val lastIdx = if (rangeEnd > 0) (rangeEnd - 1).coerceAtMost(ayahs.size - 1) else ayahs.size - 1
                    if (ayahIdx < lastIdx) ayahIdx++ else step = 2
                }, colors = ButtonDefaults.buttonColors(containerColor = GoldAccent), modifier = Modifier.fillMaxWidth().testTag("hifz_done_btn")) {
                    Text("حفظتها، الآية التالية")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { if (ayahIdx > 0) { ayahIdx--; count = 0 } }) { Text("السابقة") }
                OutlinedButton(onClick = { if (ayahIdx < ayahs.size - 1) { ayahIdx++; count = 0 } }) { Text("التالية") }
                if (a.numberInSurah in done) {
                    OutlinedButton(onClick = { MoreStore.setHifzAyah(ctx, surah, a.numberInSurah, false); tick++ }) { Text("إلغاء الحفظ") }
                }
            }
            Text(
                "النصوص من المصحف المحمّل داخل التطبيق. راجع حفظك مع شيخ متقن.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ---------------- Widget info ----------------
private data class WidgetEntry(
    val title: String,
    val desc: String,
    val provider: Class<*>,
    val preview: @Composable () -> Unit
)

@Composable
private fun WidgetPreviewBox(bg: Color = Color(0xFF0A5C4A), content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(96.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun PinButton(ctx: android.content.Context, cls: Class<*>) {
    Button(
        onClick = {
            val msg = try {
                val mgr = android.appwidget.AppWidgetManager.getInstance(ctx)
                if (android.os.Build.VERSION.SDK_INT >= 26 && mgr.isRequestPinAppWidgetSupported) {
                    val ok = mgr.requestPinAppWidget(android.content.ComponentName(ctx, cls), null, null)
                    if (ok) "تمام، وافق على الإضافة في الشاشة اللي جاية" else null
                } else null
            } catch (_: Exception) { null }
            if (msg == null) {
                android.widget.Toast.makeText(
                    ctx,
                    "الشاشة دي مش بتدعم الإضافة التلقائية: اضغط مطولًا على الشاشة الرئيسية ← الويدجت ← ترتيلي ← اختار الويدجت",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            } else {
                android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_SHORT).show()
            }
        },
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
    ) { Text("أضف للشاشة الرئيسية", color = Color.White, fontSize = 13.sp) }
}

@Composable
fun WidgetInfoScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val entries = listOf(
        WidgetEntry(
            "الصلاة على النبي",
            "ميدالية وعدّاد. كل دوسة تزوّد العداد من غير ما تفتح التطبيق.",
            com.example.data.more.SalawatWidgetProvider::class.java
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(com.example.R.drawable.medallion),
                    contentDescription = null,
                    modifier = Modifier.size(52.dp)
                )
                Text("٧", color = Color(0xFFF6EBC8), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        WidgetEntry(
            "آية اليوم",
            "آية من المصحف بتتغير كل يوم، بدون إنترنت.",
            com.example.data.more.AyahWidgetProvider::class.java
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("﴿ إِنَّ مَعَ الْعُسْرِ يُسْرًا ﴾", color = Color(0xFFF6EBC8), fontSize = 13.sp, textAlign = TextAlign.Center)
                Text("الشرح: 6", color = Color(0xFFE8B93C), fontSize = 10.sp)
            }
        },
        WidgetEntry(
            "الورد والختمة",
            "وردك النهاردة ونسبة تقدمك في الختمة.",
            com.example.data.more.KhatmaWidgetProvider::class.java
        ) {
            Column(Modifier.fillMaxWidth()) {
                Text("وردك النهاردة: ٤ صفحات", color = Color(0xFFF6EBC8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(progress = { 0.35f }, modifier = Modifier.fillMaxWidth())
                Text("٣٥٪ من الختمة", color = Color(0xFFE8B93C), fontSize = 10.sp)
            }
        },
        WidgetEntry(
            "مواقيت الصلاة",
            "الصلاة الجاية ووقتها وعدّاد تنازلي.",
            com.example.data.more.PrayerWidgetProvider::class.java
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("الصلاة الجاية", color = Color(0xFFF6EBC8), fontSize = 11.sp)
                Text("العصر ٣:٤٥ م", color = Color(0xFFE8B93C), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        },
        WidgetEntry(
            "الساعة الإسلامية",
            "ساعة كبيرة + التاريخ الهجري + الصلاة القادمة.",
            com.example.data.more.ClockWidgetProvider::class.java
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("٣:١٢", color = Color(0xFFF6EBC8), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("١٤ محرم", color = Color(0xFFE8B93C), fontSize = 11.sp)
            }
        }
    )

    SubScaffold("الويدجت", onBack) {
        Text(
            "اختار الويدجت واضغط الزر، أو أضفه من الشاشة الرئيسية: اضغط مطولًا ← الويدجت ← ترتيلي.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        entries.forEach { e ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth().testTag("widget_card_" + e.title)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WidgetPreviewBox { e.preview() }
                    Text(e.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(e.desc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    PinButton(ctx, e.provider)
                }
            }
        }
    }
}
