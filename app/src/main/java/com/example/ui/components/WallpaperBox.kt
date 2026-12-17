package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.example.data.theme.WallpaperScreen
import com.example.data.theme.WallpaperStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * يحط خلفية الشاشة المختارة ورا المحتوى، مع طبقة تعتيم تضمن وضوح النص.
 * لو الشاشة على الافتراضي، مفيش صورة ولا تعتيم — الشكل القديم بالظبط.
 */
@Composable
fun WallpaperBox(
    screen: WallpaperScreen,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val selectedId = WallpaperStore.selectedId(context, screen)
    val res = remember(selectedId, screen) { WallpaperStore.resFor(context, screen) }
    var bitmap by remember(selectedId, screen) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(selectedId, screen) {
        bitmap = if (selectedId == WallpaperStore.CUSTOM_ID) {
            withContext(Dispatchers.IO) { WallpaperStore.customBitmap(context, screen) }
        } else {
            null
        }
    }
    val hasArt = res != 0 || bitmap != null
    Box(modifier.fillMaxSize()) {
        when {
            res != 0 -> Image(
                painter = painterResource(res),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            bitmap != null -> Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        if (hasArt) {
            val base = WallpaperStore.scrimFor(dark)
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = (base + 0.20f).coerceAtMost(0.95f)),
                                Color.Black.copy(alpha = base)
                            )
                        )
                    )
            )
        }
        content()
    }
}
