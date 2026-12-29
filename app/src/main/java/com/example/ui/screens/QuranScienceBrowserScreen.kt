package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.quran.AyahInsight
import com.example.data.quran.QuranAyahInsights
import com.example.data.quran.QuranDataProvider
import com.example.data.quran.QuranSurahTextProvider
import com.example.ui.components.*
import com.example.ui.theme.KfgqpcHafsFont
import com.example.ui.theme.TarteelySerifFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class QuranScienceMode { TAFSIR, ASBAB, IRAB, MEANINGS }

/**
 * شاشات مستقلة لعلوم القرآن الكريم:
 * - التفسير (لجميع السور والآيات من المصحف المحلي)
 * - أسباب النزول (الروايات الصحيحة والمعتبرة مع توثيق المصادر)
 * - إعراب القرآن (مع المراجع)
 * - معاني الكلمات وغريب القرآن (مع المراجع)
 */
@Composable
fun QuranScienceBrowserScreen(
    mode: QuranScienceMode,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val title = when (mode) {
        QuranScienceMode.TAFSIR -> "التفسير الميسّر"
        QuranScienceMode.ASBAB -> "أسباب النزول"
        QuranScienceMode.IRAB -> "إعراب القرآن"
        QuranScienceMode.MEANINGS -> "معاني الكلمات"
    }
    val subtitle = when (mode) {
        QuranScienceMode.TAFSIR -> "تفسير الآيات مع توثيق المصدر"
        QuranScienceMode.ASBAB -> "الروايات الصحيحة والمعتبرة فقط"
        QuranScienceMode.IRAB -> "إعراب مبسط ومرتبط بالآية"
        QuranScienceMode.MEANINGS -> "غريب القرآن ومفرداته المبسطة"
    }

    val surahMap = remember { QuranDataProvider.surahList.associateBy { it.number } }
    var search by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize().testTag("quran_science_${mode.name.lowercase()}")) {
        TarteelyTopHeader(title = title, subtitle = subtitle, onBack = onBack)

        if (mode == QuranScienceMode.TAFSIR) {
            var selectedSurah by remember { mutableIntStateOf(1) }
            val ayahs by produceState(emptyList<com.example.data.model.Ayah>(), selectedSurah) {
                value = withContext(Dispatchers.IO) { QuranSurahTextProvider.getAyahsForSurah(selectedSurah) }
            }
            val filteredAyahs = remember(ayahs, search) {
                val q = search.trim()
                if (q.isEmpty()) ayahs
                else ayahs.filter { it.text.contains(q) || it.tafsir.contains(q) || it.tafsir2.contains(q) }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp, 12.dp, 14.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("ابحث في آيات أو تفسير سورة ${surahMap[selectedSurah]?.name.orEmpty()}...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (search.isNotEmpty()) IconButton(onClick = { search = "" }) { Icon(Icons.Default.Close, "مسح") }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuranDataProvider.surahList.forEach { s ->
                            FilterChip(
                                selected = selectedSurah == s.number,
                                onClick = { selectedSurah = s.number },
                                label = { Text("${s.number}. ${s.name}", fontSize = 12.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                item { ReadingSizeBar(label = "حجم خط القراءة") }
                items(filteredAyahs, key = { it.globalNumber }) { ayah ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)) {
                                    Text(
                                        "${ayah.surahName} • آية ${ayah.numberInSurah}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Row {
                                    IconButton(onClick = {
                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cb.setPrimaryClip(ClipData.newPlainText("تفسير", "${ayah.text}\n\n${ayah.tafsir}"))
                                        Toast.makeText(context, "تم النسخ", Toast.LENGTH_SHORT).show()
                                    }) { Icon(Icons.Default.ContentCopy, "نسخ") }
                                    IconButton(onClick = {
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "﴿${ayah.text}﴾ [${ayah.surahName}: ${ayah.numberInSurah}]\n\n${ayah.tafsir}")
                                        }
                                        context.startActivity(Intent.createChooser(send, "مشاركة"))
                                    }) { Icon(Icons.Default.Share, "مشاركة") }
                                }
                            }
                            Text(
                                text = ayah.text,
                                fontFamily = KfgqpcHafsFont,
                                fontSize = rsp(22f),
                                lineHeight = rsp(38f),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Text(
                                text = ayah.tafsir.ifBlank { "يتوفر التفسير الميسّر لهذه الآية من داخل المصحف عند تحميل البيانات." },
                                fontFamily = TarteelySerifFont,
                                fontSize = rsp(16f),
                                lineHeight = rsp(28f),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (ayah.tafsir2.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                ) {
                                    Text(
                                        text = ayah.tafsir2,
                                        fontSize = rsp(14f),
                                        lineHeight = rsp(24f),
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val allInsights = remember(mode) {
                QuranAyahInsights.allEntries().filter { ins ->
                    when (mode) {
                        QuranScienceMode.ASBAB -> !ins.asbabAlNuzul.isNullOrBlank()
                        QuranScienceMode.IRAB -> !ins.irab.isNullOrBlank()
                        QuranScienceMode.MEANINGS -> ins.vocab.isNotEmpty()
                        QuranScienceMode.TAFSIR -> true
                    }
                }
            }
            val ayahTextMap = remember(allInsights) {
                allInsights.associate { ins ->
                    val list = QuranSurahTextProvider.getAyahsForSurah(ins.surah)
                    (ins.surah to ins.ayah) to list.firstOrNull { it.numberInSurah == ins.ayah }?.text.orEmpty()
                }
            }
            val filtered = remember(allInsights, search) {
                val q = search.trim()
                if (q.isEmpty()) allInsights
                else allInsights.filter { ins ->
                    val sName = surahMap[ins.surah]?.name.orEmpty()
                    val vText = ayahTextMap[ins.surah to ins.ayah].orEmpty()
                    sName.contains(q) || vText.contains(q) ||
                        ins.asbabAlNuzul.orEmpty().contains(q) ||
                        ins.irab.orEmpty().contains(q) ||
                        ins.vocab.any { it.word.contains(q) || it.meaning.contains(q) }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp, 12.dp, 14.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("ابحث باسم السورة أو الآية أو الكلمة...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (search.isNotEmpty()) IconButton(onClick = { search = "" }) { Icon(Icons.Default.Close, "مسح") }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item { ReadingSizeBar(label = "حجم خط القراءة") }
                items(filtered, key = { "${it.surah}_${it.ayah}" }) { ins ->
                    val surahName = surahMap[ins.surah]?.name ?: "سورة ${ins.surah}"
                    val ayahText = ayahTextMap[ins.surah to ins.ayah].orEmpty()
                    InsightCard(
                        mode = mode,
                        surahName = surahName,
                        insight = ins,
                        ayahText = ayahText
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightCard(
    mode: QuranScienceMode,
    surahName: String,
    insight: AyahInsight,
    ayahText: String
) {
    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f

    val shareText = buildString {
        append("سورة $surahName — آية ${insight.ayah}\n")
        if (ayahText.isNotBlank()) append("﴿$ayahText﴾\n\n")
        when (mode) {
            QuranScienceMode.ASBAB -> append("${insight.asbabAlNuzul}\nالمصدر: ${insight.asbabSource}")
            QuranScienceMode.IRAB -> append("${insight.irab}\nالمرجع: ${insight.irabSource}")
            QuranScienceMode.MEANINGS -> {
                insight.vocab.forEach { append("• ${it.word}: ${it.meaning}\n") }
                append("المرجع: ${insight.vocabSource}")
            }
            QuranScienceMode.TAFSIR -> Unit
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.9.dp, if (isDark) gold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(50), color = primary.copy(alpha = 0.12f)) {
                    Text(
                        "سورة $surahName • آية ${insight.ayah}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, shareText) }
                    context.startActivity(Intent.createChooser(send, "مشاركة"))
                }) {
                    Icon(Icons.Default.Share, "مشاركة", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (ayahText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f) else Color(0xFFFAF3E3)
                ) {
                    Text(
                        text = ayahText,
                        fontFamily = KfgqpcHafsFont,
                        fontSize = rsp(20f),
                        lineHeight = rsp(36f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    )
                }
            }
            when (mode) {
                QuranScienceMode.ASBAB -> {
                    Text(insight.asbabAlNuzul.orEmpty(), fontFamily = TarteelySerifFont, fontSize = rsp(16f), lineHeight = rsp(28f))
                    Text("المصدر: ${insight.asbabSource.orEmpty()}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = gold)
                }
                QuranScienceMode.IRAB -> {
                    Text(insight.irab.orEmpty(), fontFamily = TarteelySerifFont, fontSize = rsp(16f), lineHeight = rsp(28f))
                    Text("المرجع: ${insight.irabSource}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = gold)
                }
                QuranScienceMode.MEANINGS -> {
                    insight.vocab.forEach { wm ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(wm.word, fontWeight = FontWeight.ExtraBold, fontSize = rsp(15f), color = primary)
                            Text("— ${wm.meaning}", fontSize = rsp(14f), lineHeight = rsp(22f), modifier = Modifier.weight(1f))
                        }
                    }
                    Text("المرجع: ${insight.vocabSource}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = gold)
                }
                QuranScienceMode.TAFSIR -> Unit
            }
        }
    }
}
