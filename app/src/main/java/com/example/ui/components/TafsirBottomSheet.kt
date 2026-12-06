package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Ayah
import com.example.ui.components.ReadingSizeBar
import com.example.ui.components.rsp
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.ParchmentBorder
import com.example.ui.theme.ParchmentSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TafsirBottomSheet(
    ayah: Ayah?,
    onDismiss: () -> Unit,
    onBookmark: (Ayah) -> Unit,
    onShareAyah: (Ayah) -> Unit,
    onPlayFromHere: ((Ayah) -> Unit)? = null
) {
    if (ayah == null) return
    val context = LocalContext.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        modifier = Modifier.testTag("tafsir_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header: Surah & Ayah number
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "سورة ${ayah.surahName}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                    Text(
                        text = "الآية (${ayah.numberInSurah}) • الجزء ${ayah.juz} • صفحة ${ayah.page}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "إغلاق",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            ReadingSizeBar()

            // Ayah Quranic Text Box
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GoldAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                color = ParchmentSurface
            ) {
                Text(
                    text = "﴿ ${ayah.text} ﴾",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = rsp(24f),
                        lineHeight = rsp(40f),
                        textAlign = TextAlign.Center,
                        color = Color(0xFF143026)
                    ),
                    modifier = Modifier.padding(12.dp)
                )
            }

            // Tafsir Al-Muyassar Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(GoldAccent)
                )
                Text(
                    text = "التفسير الميسّر:",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = GoldAccent
                    )
                )
            }

            // Tafsir text
            Text(
                text = ayah.tafsir,
                style = MaterialTheme.typography.bodyLarge.copy(
                    lineHeight = 26.sp,
                    textAlign = TextAlign.Start,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )

            if (ayah.tafsir2.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(GoldAccent))
                    Text(
                        text = "المختصر في التفسير:",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = GoldAccent)
                    )
                }
                Text(
                    text = ayah.tafsir2,
                    modifier = Modifier.testTag("tafsir_mokhtasar_text"),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = rsp(16f), lineHeight = rsp(28f), textAlign = TextAlign.Start, color = MaterialTheme.colorScheme.onSurface)
                )
            }

            HorizontalDivider(color = ParchmentBorder)

            // Action Buttons (Copy, Bookmark, Share)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText(
                            "آية وتفسير",
                            "﴿ ${ayah.text} ﴾ [سورة ${ayah.surahName}: ${ayah.numberInSurah}]\nالتفسير الميسر: ${ayah.tafsir}${if (ayah.tafsir2.isNotBlank()) "\nالمختصر في التفسير: ${ayah.tafsir2}" else ""}\n- عبر تطبيق ترتيلي"
                        )
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "تم نسخ الآية والتفسير بنجاح", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f).testTag("copy_tafsir_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("نسخ")
                }

                OutlinedButton(
                    onClick = {
                        onBookmark(ayah)
                        Toast.makeText(context, "تم حفظ العلامة المرجعية", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f).testTag("bookmark_tafsir_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حفظ علامة")
                }

                if (onPlayFromHere != null) {
                    OutlinedButton(
                        onClick = { onPlayFromHere(ayah) },
                        modifier = Modifier.weight(1f).testTag("play_from_here_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ابدأ التلاوة من هنا")
                    }
                }

                Button(
                    onClick = {
                        onShareAyah(ayah)
                    },
                    modifier = Modifier.weight(1f).testTag("share_tafsir_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("مشاركة")
                }
            }
        }
    }
}
