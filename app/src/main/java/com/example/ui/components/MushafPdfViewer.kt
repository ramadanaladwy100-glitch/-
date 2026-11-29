package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.mushaf.MushafPdfManager
import com.example.data.mushaf.MushafState
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun MushafPdfViewer(
    manager: MushafPdfManager,
    modifier: Modifier = Modifier
) {
    val state by manager.state.collectAsState()

    Box(modifier = modifier.fillMaxSize()) {
        when (val s = state) {
            is MushafState.NotDownloaded -> {
                MushafDownloadPrompt(
                    progress = null,
                    error = null,
                    onStart = { manager.download() }
                )
            }
            is MushafState.Downloading -> {
                MushafDownloadPrompt(
                    progress = s.progress,
                    error = null,
                    onStart = {}
                )
            }
            is MushafState.Failed -> {
                MushafDownloadPrompt(
                    progress = null,
                    error = s.message,
                    onStart = { manager.download() }
                )
            }
            is MushafState.Ready -> {
                MushafPdfPager(pdfFile = s.file)
            }
        }
    }
}

@Composable
private fun MushafDownloadPrompt(
    progress: Float?,
    error: String?,
    onStart: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "المصحف المصوَّر (PDF)",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = EmeraldPrimary)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "مصحف حفص عن عاصم (604 صفحات) من مصدر موثوق (إسلام ويب - وزارة الأوقاف والشؤون الإسلامية بقطر). يتم تنزيله مرة واحدة فقط ثم يعمل بدون إنترنت.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        if (progress != null) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(64.dp),
                color = EmeraldPrimary,
                trackColor = EmeraldPrimary.copy(alpha = 0.15f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "جارٍ تنزيل المصحف... ${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
            )
        } else {
            if (error != null) {
                Text(
                    text = "تعذر التنزيل: $error",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            Button(
                onClick = onStart,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text(if (error != null) "إعادة المحاولة" else "تنزيل المصحف الآن", color = Color.White)
            }
        }
    }
}

@Composable
private fun MushafPdfPager(pdfFile: File) {
    val rendererMutex = remember { Mutex() }
    val rendererHolder = remember(pdfFile) {
        val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
        PdfRenderer(pfd) to pfd
    }
    DisposableEffect(pdfFile) {
        onDispose {
            try {
                rendererMutex.tryLock()
                rendererHolder.first.close()
                rendererHolder.second.close()
            } catch (_: Exception) {
            }
        }
    }

    val pageCount = remember(rendererHolder) { rendererHolder.first.pageCount }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            MushafPdfPage(
                renderer = rendererHolder.first,
                rendererMutex = rendererMutex,
                pageIndex = pageIndex
            )
        }

        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
        ) {
            Text(
                text = "صفحة ${pagerState.currentPage + 1} من $pageCount",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = EmeraldPrimary),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun MushafPdfPage(
    renderer: PdfRenderer,
    rendererMutex: Mutex,
    pageIndex: Int
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, pageIndex) {
        value = withContext(Dispatchers.IO) {
            rendererMutex.withLock {
                try {
                    val page = renderer.openPage(pageIndex)
                    val width = 1200
                    val height = (page.height.toFloat() / page.width * width).toInt()
                    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()
                    bmp
                } catch (e: Exception) {
                    null
                }
            }
        }
    }

    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFE9F2EA))
            .pointerInput(pageIndex) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    }
                )
            }
            .then(
                if (scale > 1f) {
                    Modifier.pointerInput(pageIndex) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 4f)
                            offset += pan
                            if (scale <= 1f) offset = Offset.Zero
                        }
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "صفحة المصحف ${pageIndex + 1}",
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    ),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit
            )
        } else {
            CircularProgressIndicator(color = GoldAccent)
        }
    }
}
