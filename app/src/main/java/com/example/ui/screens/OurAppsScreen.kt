package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.more.OurApp
import com.example.data.more.OurAppsCatalog
import kotlinx.coroutines.CancellationException

@Composable
internal fun OurAppsScreen(onBack: () -> Unit, load: suspend () -> List<OurApp> = OurAppsCatalog::load) {
    val context = LocalContext.current
    var attempt by remember { mutableIntStateOf(0) }
    var apps by remember { mutableStateOf<List<OurApp>?>(null) }
    var error by remember { mutableStateOf(false) }
    var openError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(attempt) {
        try {
            apps = load()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            error = true
        }
    }
    SubScaffold("تطبيقاتنا", onBack) {
        val current = apps
        when {
            error || current?.isEmpty() == true -> {
                Text(if (error) "مش قادرين نجيب التطبيقات دلوقتي. اتأكد من اتصال الإنترنت." else "مفيش روابط تنزيل متاحة دلوقتي.")
                OutlinedButton(onClick = { error = false; apps = null; attempt++ }) { Text("حاول تاني") }
            }
            current == null -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally), strokeWidth = 2.dp)
            else -> {
                current.forEach { app ->
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("our_app_${app.id}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Apps, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(app.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(app.description, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = {
                                openError = try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(app.url)))
                                    null
                                } catch (_: RuntimeException) {
                                    app.id
                                }
                            }) { Text(if (app.direct) "تنزيل" else "فتح رابط التنزيل") }
                            if (openError == app.id) Text("مش قادرين نفتح الرابط على جهازك.", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
