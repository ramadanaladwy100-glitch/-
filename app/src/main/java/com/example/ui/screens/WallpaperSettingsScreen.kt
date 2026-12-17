package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.theme.WallpaperScreen
import com.example.data.theme.WallpaperStore
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * قسم «الخلفيات والمظهر»: اختيار خلفية لكل شاشة مع معاينة قبل التطبيق،
 * إضافة صورة من الجهاز، وزر رجوع للافتراضي. الاختيار بيتحفظ فورًا.
 */
@Composable
fun WallpaperSettingsScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    var revision by remember { mutableStateOf(0) }

    Scaffold(
        modifier = modifier.testTag("wallpaper_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("wallpaper_back")) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = MaterialTheme.colorScheme.primary)
                }
                Text(
                    "الخلفيات والمظهر",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "اختار خلفية لكل شاشة. المعاينة بتوريك الشكل قبل التطبيق، والاختيار بيتحفظ لوحده. " +
                        "شاشة قراءة المصحف مالهاش خلفية — الورق بيفضل فاتح ومريح للقراية.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(
                count = WallpaperScreen.entries.size,
                key = { index -> WallpaperScreen.entries[index].key + "_" + revision }
            ) { index ->
                val screen = WallpaperScreen.entries[index]
                WallpaperPickerCard(
                    screen = screen,
                    dark = dark,
                    onChanged = { revision++ }
                )
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun WallpaperPickerCard(
    screen: WallpaperScreen,
    dark: Boolean,
    onChanged: () -> Unit
) {
    val context = LocalContext.current
    val selectedId = WallpaperStore.selectedId(context, screen)
    val options = WallpaperStore.optionsFor(context, screen)
    var customPreview by remember(selectedId) { mutableStateOf<Bitmap?>(null) }
    var showGallery by remember { mutableStateOf(false) }
    var previewItem by remember { mutableStateOf<com.example.data.theme.WallpaperGallery.Item?>(null) }

    LaunchedEffect(selectedId) {
        customPreview = if (selectedId == WallpaperStore.CUSTOM_ID) {
            withContext(Dispatchers.IO) { WallpaperStore.customBitmap(context, screen) }
        } else {
            null
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val ok = WallpaperStore.importCustom(context, screen, uri)
            if (ok) onChanged()
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().testTag("wallpaper_card_${screen.key}")
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(screen.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))

            // معاينة: نفس التعتيم اللي بيتطبق فعليًا
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                val res = if (selectedId == WallpaperStore.CUSTOM_ID) 0 else WallpaperStore.resFor(context, screen)
                when {
                    res != 0 -> Image(
                        painterResource(res), null,
                        Modifier.fillMaxSize(), contentScale = ContentScale.Crop
                    )
                    customPreview != null -> Image(
                        customPreview!!.asImageBitmap(), null,
                        Modifier.fillMaxSize(), contentScale = ContentScale.Crop
                    )
                }
                if (res != 0 || customPreview != null) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = WallpaperStore.scrimFor(dark)))
                    )
                }
                Column(
                    Modifier.fillMaxSize().padding(10.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "معاينة: ${screen.title}",
                        color = if (res != 0 || customPreview != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "نص توضيحي للتأكد إن الكلام واضح فوق الخلفية",
                        color = if (res != 0 || customPreview != null) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { option ->
                    val selected = option.id == selectedId
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) EmeraldPrimary else GoldAccent.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    WallpaperStore.setSelected(context, screen, option.id)
                                    onChanged()
                                }
                                .testTag("wallpaper_option_${screen.key}_${option.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                option.res != 0 -> Image(
                                    painterResource(option.res), null,
                                    Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                option.id == WallpaperStore.CUSTOM_ID && customPreview != null -> Image(
                                    customPreview!!.asImageBitmap(), null,
                                    Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                option.id == WallpaperStore.DEFAULT_ID -> Icon(
                                    Icons.Default.Restore, null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                else -> Icon(Icons.Default.Image, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (selected) {
                                Icon(
                                    Icons.Default.CheckCircle, "مختارة",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.align(Alignment.TopEnd).size(16.dp)
                                )
                            }
                        }
                        Text(option.title, fontSize = 9.sp, maxLines = 1, modifier = Modifier.width(58.dp), textAlign = TextAlign.Center)
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = { showGallery = true },
                modifier = Modifier.fillMaxWidth().testTag("wallpaper_gallery_${screen.key}")
            ) { Text("المعرض (${com.example.data.theme.WallpaperGallery.items.size} خلفية)", fontSize = 12.sp) }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { picker.launch(arrayOf("image/*")) },
                    modifier = Modifier.weight(1f).testTag("wallpaper_pick_${screen.key}")
                ) { Text("صورة من الجهاز", fontSize = 12.sp) }
                TextButton(
                    onClick = {
                        WallpaperStore.reset(context, screen)
                        onChanged()
                    },
                    modifier = Modifier.testTag("wallpaper_reset_${screen.key}")
                ) { Text("رجوع للافتراضي", fontSize = 12.sp, color = MaterialTheme.colorScheme.error) }
            }
        }
    }

    if (showGallery) {
        AlertDialog(
            onDismissRequest = { showGallery = false },
            title = { Text("المعرض — ${screen.title}", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Column(
                    Modifier
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    com.example.data.theme.WallpaperGallery.styles.forEach { style ->
                        Text(style.title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = EmeraldPrimary)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            com.example.data.theme.WallpaperGallery.byStyle(style.key).forEach { item ->
                                Image(
                                    painter = painterResource(item.res),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp, 114.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            width = if (item.id == selectedId) 2.dp else 1.dp,
                                            color = if (item.id == selectedId) EmeraldPrimary else GoldAccent.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            previewItem = item
                                            showGallery = false
                                        }
                                        .testTag("gallery_item_${item.id.replace(":", "_")}")
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showGallery = false }) { Text("إغلاق") } }
        )
    }

    previewItem?.let { item ->
        AlertDialog(
            onDismissRequest = { previewItem = null },
            title = { Text("معاينة الخلفية", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(item.res),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .heightIn(max = 320.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "الخلفية دي مدمجة جوه التطبيق بدقة ١٠٨٠×١٩٢٠ — تنفع للشاشة أو كخلفية للموبايل.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Column(Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            WallpaperStore.setSelected(context, screen, item.id)
                            previewItem = null
                            onChanged()
                        },
                        modifier = Modifier.fillMaxWidth().testTag("preview_apply")
                    ) { Text("طبّقها على ${screen.title}", fontSize = 12.sp) }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            val ok = com.example.data.theme.WallpaperExporter.setAsDeviceWallpaper(context, item.res)
                            Toast.makeText(
                                context,
                                if (ok) "اتعيّنت خلفية للموبايل" else "مقدرتش أعيّنها، جرّب من إعدادات الجهاز",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth().testTag("preview_set_device")
                    ) { Text("تعيين كخلفية للموبايل", fontSize = 12.sp) }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            val msg = try {
                                "اتحفظت في " + com.example.data.theme.WallpaperExporter.saveToPictures(context, item.res, item.id.replace("g:", ""))
                            } catch (e: Exception) {
                                "مقدرتش أحفظ: ${e.message}"
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        },
                        modifier = Modifier.fillMaxWidth().testTag("preview_save")
                    ) { Text("حفظ في صور الهاتف", fontSize = 12.sp) }
                    Spacer(Modifier.height(2.dp))
                    TextButton(
                        onClick = { previewItem = null },
                        modifier = Modifier.fillMaxWidth().testTag("preview_back")
                    ) { Text("رجوع", fontSize = 12.sp) }
                }
            }
        )
    }
}
