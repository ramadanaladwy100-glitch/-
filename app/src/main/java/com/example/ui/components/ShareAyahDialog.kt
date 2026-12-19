package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.Ayah
import com.example.data.more.FontPrefs
import com.example.data.quran.AyahImageRenderer
import com.example.data.theme.WallpaperGallery
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent

@Composable
fun ShareAyahDialog(
    ayah: Ayah?,
    onDismiss: () -> Unit
) {
    if (ayah == null) return
    val context = LocalContext.current
    var bgId by remember { mutableStateOf(WallpaperGallery.items.first().id) }
    val bg = WallpaperGallery.find(bgId) ?: WallpaperGallery.items.first()
    val preview = remember(ayah, bgId) {
        AyahImageRenderer.bitmap(
            context = context,
            ayahText = ayah.text,
            surahName = ayah.surahName,
            ayahNumber = ayah.numberInSurah,
            backgroundRes = bg.res,
            quranFontId = FontPrefs.quranFont.value
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("share_ayah_dialog"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مشاركة الآية الكريمة",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                // معاينة حقيقية للصورة اللي هتتبعت: نفس اللي بيترسم في الملف
                if (preview != null) {
                    Image(
                        bitmap = preview.asImageBitmap(),
                        contentDescription = "معاينة الآية كصورة",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .testTag("ayah_image_preview")
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.verticalGradient(listOf(EmeraldDark, EmeraldPrimary)))
                            .border(2.dp, GoldAccent, RoundedCornerShape(18.dp))
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "﴿ ${ayah.text} ﴾",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                lineHeight = 34.sp,
                                textAlign = TextAlign.Center
                            )
                        )
                    }
                }

                Text("خلفية الصورة", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    items(WallpaperGallery.items) { item ->
                        val selected = item.id == bgId
                        Image(
                            painter = painterResource(item.res),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) GoldAccent else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .testTag("ayah_bg_${item.id}")
                        )
                    }
                }

                Button(
                    onClick = {
                        val bmp = preview ?: AyahImageRenderer.bitmap(
                            context, ayah.text, ayah.surahName, ayah.numberInSurah, bg.res, FontPrefs.quranFont.value
                        )
                        val file = bmp?.let { AyahImageRenderer.save(context, it) }
                        if (file != null) {
                            context.startActivity(Intent.createChooser(AyahImageRenderer.share(context, file), "مشاركة الآية كصورة"))
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_ayah_image_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("شارك الآية كصورة", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "﴿ ${ayah.text} ﴾\n[سورة ${ayah.surahName}: ${ayah.numberInSurah}]\n\nتمت المشاركة عبر تطبيق ترتيلي"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "مشاركة الآية"))
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("send_share_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("مشاركة كرسالة نصية", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
