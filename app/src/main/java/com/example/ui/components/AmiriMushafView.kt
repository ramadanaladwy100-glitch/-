package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.mushaf.AmiriMushafManager
import com.example.data.mushaf.MushafState
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * المصحف الأميري (طبعة مصر، الملك فؤاد ١٩٢٤) — يُنزَّل مرة واحدة كملف PDF ثم تُرسم صفحاته من الجهاز.
 * آخر صفحة لكل طبعة محفوظة لوحدها، فالتبديل بين المدينة والأميري مابيضيّعش مكان حد.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmiriMushafView(
    manager: AmiriMushafManager,
    onSwitchToMadinah: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tarteeli_mushaf", android.content.Context.MODE_PRIVATE) }
    val state by manager.state.collectAsState()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp

    Column(modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "المصحف الأميري (مصر)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onSwitchToMadinah, modifier = Modifier.testTag("amiri_back_madinah")) {
                    Text("مصحف المدينة", fontSize = 12.sp)
                }
            }
        }
        when (val st = state) {
            is MushafState.NotDownloaded -> Column(
                Modifier.fillMaxSize().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    "المصحف الأميري، طبعة المطبعة الأميرية بالقاهرة ١٩٢٤ (٨٢٧ صفحة). النسخة المصوّرة من مكتبة جامعة برينستون، والكتاب في الملكية العامة.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text("الحجم: حوالي ٧٩ ميجا، يُنزَّل مرة واحدة.", fontSize = 12.sp, color = GoldAccent)
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { manager.download() },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.testTag("amiri_download_btn")
                ) { Text("تنزيل المصحف الأميري", color = Color.White) }
                if (manager.downloadedBytes() > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text("فيه ${manager.downloadedBytes() / (1024 * 1024)} ميجا منزّلة، هيكمّل من مكانها.", fontSize = 12.sp)
                }
            }
            is MushafState.Downloading -> Column(
                Modifier.fillMaxSize().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                LinearProgressIndicator(progress = { st.progress }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Text("جارٍ تنزيل المصحف الأميري… ${(st.progress * 100).toInt()}%", fontWeight = FontWeight.Bold)
                TextButton(onClick = { manager.cancelDownload() }) { Text("إيقاف مؤقت", color = MaterialTheme.colorScheme.error) }
            }
            is MushafState.Failed -> Column(
                Modifier.fillMaxSize().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("تعذر التنزيل: ${st.message}", color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { manager.download() }) { Text("جرّب تاني") }
            }
            is MushafState.Ready -> {
                val holder = remember(st.file) {
                    try {
                        val pfd = ParcelFileDescriptor.open(st.file, ParcelFileDescriptor.MODE_READ_ONLY)
                        PdfRenderer(pfd) to pfd
                    } catch (e: Exception) { null }
                }
                DisposableEffect(holder) {
                    onDispose { try { holder?.first?.close(); holder?.second?.close() } catch (_: Exception) {} }
                }
                val renderer = holder?.first
                if (renderer == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("تعذر فتح الملف") }
                    return@Column
                }
                val pageCount = renderer.pageCount
                val pagerState = rememberPagerState(
                    initialPage = (prefs.getInt("amiri_last_page", 1) - 1).coerceIn(0, pageCount - 1),
                    pageCount = { pageCount }
                )
                LaunchedEffect(pagerState.currentPage) {
                    prefs.edit().putInt("amiri_last_page", pagerState.currentPage + 1).apply()
                }
                val mutex = remember { Mutex() }
                Text(
                    "صفحة ${pagerState.currentPage + 1} من $pageCount",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                )
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize().background(Color(0xFFF7F2E7)).testTag("amiri_pager"),
                    beyondViewportPageCount = 1
                ) { index ->
                    val bmp by produceState<Bitmap?>(null, index) {
                        value = withContext(Dispatchers.IO) {
                            mutex.withLock {
                                try {
                                    val w = (screenWidthDp * 2.2f).toInt().coerceIn(700, 1600)
                                    val p = renderer.openPage(index)
                                    val h = (p.height.toFloat() / p.width * w).toInt()
                                    val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                    b.eraseColor(android.graphics.Color.WHITE)
                                    p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    p.close(); b
                                } catch (e: Exception) { null }
                            }
                        }
                    }
                    val b = bmp
                    if (b != null) Image(
                        b.asImageBitmap(),
                        contentDescription = "صفحة ${index + 1}",
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.FillWidth
                    ) else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
            }
        }
    }
}
