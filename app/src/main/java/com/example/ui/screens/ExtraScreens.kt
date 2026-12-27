@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.InteractiveTasbeehWidget
import com.example.ui.viewmodel.TarteeliViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

@Composable
internal fun ExtraFrame(title: String, onBack: () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(title, fontWeight = FontWeight.Bold, fontSize = com.example.ui.screens.creamTitleSize()) }, navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") }
        })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp, 8.dp, 16.dp, 36.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = body)
    }
}
@Composable
fun TasbeehFullScreen(vm: TarteeliViewModel, onBack: () -> Unit) {
    val preset by vm.activeTasbeehPreset.collectAsState()
    val count by vm.currentTasbeehCount.collectAsState()
    ExtraFrame("السبحة الإلكترونية", onBack) {
        InteractiveTasbeehWidget(count, preset, onTap = { vm.tapTasbeeh() }, onReset = { vm.resetTasbeeh() }, presets = vm.azkarRepo.tasbeehPresets, onSelectPreset = { vm.selectTasbeehPreset(it) })
        Text("يمكنك اختيار أذكار أخرى من قسم الأذكار والتسبيح.")
        Button(onClick = { vm.setTab(com.example.ui.viewmodel.AppNavTab.AZKAR) }) { Text("اختيار الذكر") }
    }
}
@Composable
fun HijriCalendarScreen(onBack: () -> Unit) {
    var offset by remember { mutableIntStateOf(0) }
    val today = remember { android.icu.util.IslamicCalendar().apply { calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA } }
    val cal = remember(offset) { (today.clone() as android.icu.util.IslamicCalendar).apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, offset) } }
    val months = com.example.data.more.HijriUtils.MONTHS_AR
    val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val blank = cal.get(Calendar.DAY_OF_WEEK) - 1
    val ctx = LocalContext.current
    val pref = remember { ctx.getSharedPreferences("tarteeli_more", Context.MODE_PRIVATE) }
    var adjust by remember { mutableIntStateOf(pref.getInt("hijri_adjust", 0)) }
    ExtraFrame("التقويم الهجري", onBack) {
        Text("تقويم أم القرى الحسابي. قد يختلف يومًا عن رؤية الهلال في بلدك.", fontSize = 13.sp)
        val adjusted = (today.clone() as android.icu.util.IslamicCalendar).apply { add(Calendar.DAY_OF_MONTH, adjust) }
        Text("اليوم: ${adjusted.get(Calendar.DAY_OF_MONTH)} ${months[adjusted.get(Calendar.MONTH)]} ${adjusted.get(Calendar.YEAR)} هـ", fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { offset-- }) { Text("السابق") }
            Text("${months[cal.get(Calendar.MONTH)]} ${cal.get(Calendar.YEAR)}", fontWeight = FontWeight.Bold)
            TextButton(onClick = { offset++ }) { Text("التالي") }
        }
        Row { listOf("أحد", "اثن", "ثلا", "أرب", "خمي", "جمع", "سبت").forEach { Text(it, Modifier.weight(1f), fontSize = 12.sp) } }
        (0 until ((blank + days + 6) / 7)).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { day ->
                    val n = week * 7 + day - blank + 1
                    Box(Modifier.weight(1f).height(40.dp), contentAlignment = Alignment.Center) {
                        if (n in 1..days) Text("$n", fontWeight = if (offset == 0 && n == today.get(Calendar.DAY_OF_MONTH)) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
        val monthOccasions = com.example.data.more.HijriUtils.occasionsOfMonth(cal.get(Calendar.MONTH))
        if (monthOccasions.isNotEmpty()) {
            Text("مناسبات الشهر", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            monthOccasions.forEach { oc ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${oc.day}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(oc.title, fontSize = 13.sp)
                        if (oc.note.isNotBlank()) Text(oc.note, fontSize = 11.sp)
                    }
                }
            }
            Text("التواريخ حسابية على أم القرى، وقد تختلف يومًا بحسب رؤية الهلال في بلدك.", fontSize = 11.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("تصحيح عرض تاريخ اليوم: $adjust يوم", Modifier.weight(1f))
            TextButton(onClick = {
                adjust = (adjust - 1).coerceAtLeast(-2)
                pref.edit().putInt("hijri_adjust", adjust).apply()
                com.example.data.more.WidgetConfigStore.refreshAll(ctx)
            }) { Text("−") }
            TextButton(onClick = {
                adjust = (adjust + 1).coerceAtMost(2)
                pref.edit().putInt("hijri_adjust", adjust).apply()
                com.example.data.more.WidgetConfigStore.refreshAll(ctx)
            }) { Text("+") }
        }
        Text("التصحيح للعرض هنا فقط، ولا يغيّر حساب مواقيت الصلاة أو تذكير الصيام.", fontSize = 12.sp)
    }
}
@Composable
fun ReaderToolsScreen(vm: TarteeliViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val sleep by vm.sleepMinutes.collectAsState()
    val font by vm.quranFontSize.collectAsState()
    var message by remember { mutableStateOf("") }
    var pendingImport by remember { mutableStateOf<android.net.Uri?>(null) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            message = try { withContext(Dispatchers.IO) { com.example.data.more.BackupStore.export(ctx, uri) }; "تم حفظ النسخة الاحتياطية" } catch (_: Exception) { "تعذر حفظ الملف" }
        }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pendingImport = uri }
    if (pendingImport != null) AlertDialog(onDismissRequest = { pendingImport = null }, title = { Text("استعادة النسخة؟") },
        text = { Text("سيتم استبدال العلامات والتقدم والإعدادات الموجودة بالنسخة المختارة. التحميلات الصوتية ليست ضمن النسخة. أغلق التطبيق وافتحه بعد الاستعادة.") },
        confirmButton = { TextButton(onClick = {
            val uri = pendingImport!!; pendingImport = null
            scope.launch { message = try { withContext(Dispatchers.IO) { com.example.data.more.BackupStore.restore(ctx, uri) }; "تمت الاستعادة. أغلق التطبيق وافتحه من جديد." } catch (_: Exception) { "الملف غير صالح أو تعذرت الاستعادة" } }
        }) { Text("استعادة") } }, dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("إلغاء") } })
    ExtraFrame("أدوات القارئ", onBack) {
        var changedName by remember { mutableStateOf(ctx.getSharedPreferences("tarteeli_profile", Context.MODE_PRIVATE).getString("name", "") ?: "") }
        OutlinedTextField(changedName, onValueChange = { changedName = it.take(40) }, label = { Text("اسمك") }, singleLine = true)
        OutlinedButton(enabled = changedName.isNotBlank(), onClick = { ctx.getSharedPreferences("tarteeli_profile", Context.MODE_PRIVATE).edit().putString("name", changedName.trim()).apply(); message = "تم حفظ الاسم" }) { Text("تغيير الاسم") }
        Text("مؤقت النوم", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(if (sleep > 0) "يتوقف الصوت بعد $sleep دقيقة" else "المؤقت متوقف")
        listOf(listOf(0,15,30), listOf(45,60,90)).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { m ->
            OutlinedButton(onClick = { vm.setSleepTimer(m) }) { Text(if (m == 0) "إلغاء" else "$m د") }
        } } }
        Text("يعمل مع التلاوات والإذاعة ومشغل الصوت. قراءة الصفحة آية بآية لها زر إيقاف مستقل.", fontSize = 12.sp)
        HorizontalDivider()
        Text("حجم خط المصحف النصي: ${font.toInt()}", fontWeight = FontWeight.Bold)
        Slider(value = font, onValueChange = { vm.changeQuranFontSize(it - font) }, valueRange = 18f..40f, steps = 10)
        Text("المصحف المصور يحتفظ بالشكل الأصلي. استخدم التكبير أو زر الوضع الليلي داخله.", fontSize = 12.sp)
        HorizontalDivider()
        Text("نسخ احتياطي واستعادة", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("يشمل العلامات وتقدم الورد والختمة والحفظ ومتابعة الصلاة والإعدادات. لا يشمل ملفات الصوت أو المصحف المصور.")
        Button(onClick = { export.launch("tarteeli-backup.json") }) { Text("تصدير نسخة احتياطية") }
        OutlinedButton(onClick = { restore.launch(arrayOf("application/json", "text/*")) }) { Text("استيراد نسخة احتياطية") }
        if (message.isNotBlank()) Text(message)
        HorizontalDivider()
        Text("مصادر المحتوى", fontWeight = FontWeight.Bold)
        Text("نص القرآن والتفسير الميسر: api.alquran.cloud\nالمختصر في التفسير: موسوعة القرآن الكريم quranenc.com\nتلاوات السور: mp3quran.net\nتلاوة الآيات: everyayah.com\nتلاوة الشحات محمد أنور: archive.org/details/way2sona_20151219_2128\nتسجيل الأذان المنسوب لنصر الدين طوبار: archive.org/details/20201209_20201209_0854\nأذان رفعت والمنشاوي وعبد الباسط: archive.org/details/AdhaN_Divers_up-by-muslem\nالأذان المصري: archive.org/details/Mp3CollectionAdzan (CC BY-NC-ND 4.0)", fontSize = 12.sp)
        Text("صفحات مصحف المدينة النبوية: مجمع الملك فهد لطباعة المصحف الشريف، عبر مشروع quran-ws/quran-svg (طبقة البيانات CC BY 4.0). تُنزَّل مرة واحدة وتُحفظ على الجهاز.", fontSize = 12.sp)
        Text("نصوص كتب الحديث: مشروع fawazahmed0/hadith-api (Unlicense، ملكية عامة).", fontSize = 12.sp)
        Text("مكتبة القراء تعرض فقط السور الموجودة لدى المصدر. محمد رفعت: 31 سورة، إسلام صبحي: 109 سور. لم نعثر على مصدر موثوق لمحمد الشناوي بالاسم نفسه.", fontSize = 12.sp)
    }
}
