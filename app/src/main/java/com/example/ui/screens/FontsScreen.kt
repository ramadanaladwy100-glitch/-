package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.more.FontPrefs
import com.example.ui.theme.AppFont
import com.example.ui.theme.AppFontList

/**
 * شاشة الخطوط: خط لواجهة التطبيق وخط تاني لنص المصحف.
 * كل الخطوط المضمّنة برخصة OFL، والمعاينة بتظهر بخطها نفسه قبل ما يختار.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FontsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var appId by remember { mutableStateOf(FontPrefs.appFont.value) }
    var quranId by remember { mutableStateOf(FontPrefs.quranFont.value) }

    Column(Modifier.fillMaxSize().testTag("fonts_screen")) {
        TopAppBar(
            title = { Text("الخطوط", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "خط التطبيق",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("fonts_app_header")
            )
            Text(
                "بيتغيّر شكل الكلام في كل التطبيق.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AppFontList.forEach { f ->
                FontRow(
                    font = f,
                    selected = appId == f.id,
                    preview = "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ",
                    tag = "font_app_" + f.id
                ) {
                    appId = f.id
                    FontPrefs.setApp(ctx, f.id)
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                "خط نص المصحف",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("fonts_quran_header")
            )
            Text(
                "بيتغيّر خط المصحف النصي (الوضع النصي). صفحات المصحف المصوّرة مش بتتأثر بالخط.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AppFontList.filter { it.forMushaf }.forEach { f ->
                FontRow(
                    font = f,
                    selected = quranId == f.id,
                    preview = "إِنَّ مَعَ الْعُسْرِ يُسْرًا",
                    tag = "font_quran_" + f.id
                ) {
                    quranId = f.id
                    FontPrefs.setQuran(ctx, f.id)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "كل الخطوط دي برخصة SIL Open Font License 1.1 (مجانية للاستخدام والنشر)، ونص الرخصة محفوظ جوه التطبيق مع كل خط.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("fonts_license_note")
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FontRow(font: AppFont, selected: Boolean, preview: String, tag: String, onClick: () -> Unit) {
    val family: FontFamily = font.family ?: FontFamily.Default
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.testTag(tag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                Text(
                    font.label,
                    fontFamily = family,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    preview,
                    fontFamily = family,
                    fontSize = 19.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    font.license,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    }
}
