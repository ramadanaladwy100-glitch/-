package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.assistant.DeepSeekClient
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.launch

private data class AssistantChatMessage(val role: String, val content: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeepSeekAssistantScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tarteeli_deepseek", android.content.Context.MODE_PRIVATE) }
    var proxyUrl by remember { mutableStateOf(prefs.getString("proxy_url", "").orEmpty()) }
    var accessKey by remember { mutableStateOf(prefs.getString("app_key", "").orEmpty()) }
    var editingUrl by remember { mutableStateOf(proxyUrl) }
    var editingKey by remember { mutableStateOf(accessKey) }
    var showSettings by remember { mutableStateOf(proxyUrl.isBlank() || accessKey.isBlank()) }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val messages = remember {
        mutableStateListOf(
            AssistantChatMessage(
                "assistant",
                "أهلًا بيك في مساعد ترتيلي الذكي. أقدر أساعدك في استخدام التطبيق وتنظيم وردك وفهم أدواته.\n\nتنبيه: لست جهة للإفتاء، ولن أقدّم أحكامًا شرعية أو أنشئ آيات وأحاديث. ارجع للمصادر المعتمدة داخل التطبيق في المسائل الدينية."
            )
        )
    }

    LaunchedEffect(messages.size, sending) {
        val lastIndex = messages.lastIndex + if (sending) 1 else 0
        if (lastIndex >= 0) listState.animateScrollToItem(lastIndex)
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { if (proxyUrl.isNotBlank() && accessKey.isNotBlank()) showSettings = false },
            title = { Text("إعداد اتصال المساعد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("أدخل رابط الخادم اللي نشرته، ومفتاح الوصول اللي ظبطته في الخادم. متحطش مفتاح DeepSeek هنا أبدًا.", style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = editingUrl,
                        onValueChange = { editingUrl = it.trim(); error = null },
                        label = { Text("رابط الخادم HTTPS") },
                        placeholder = { Text("https://your-worker.workers.dev") },
                        singleLine = true,
                        isError = error?.contains("رابط") == true,
                        supportingText = { if (error?.contains("رابط") == true) Text(error.orEmpty()) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editingKey,
                        onValueChange = { editingKey = it.trim(); error = null },
                        label = { Text("مفتاح الوصول (X-App-Key)") },
                        placeholder = { Text("المفتاح اللي ظبطته في الخادم") },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("مفتاح DeepSeek نفسه محفوظ على الخادم فقط. مفتاح الوصول بيتحفظ على تليفونك وبيتبعت مع كل طلب.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val candidate = editingUrl.trim().trimEnd('/')
                    val key = editingKey.trim()
                    when {
                        !(candidate.startsWith("https://") && candidate.length < 240) ->
                            error = "اكتب رابطًا صحيحًا يبدأ بـ https://"
                        key.length < 8 ->
                            error = "مفتاح الوصول لازم 8 حروف على الأقل"
                        else -> {
                            proxyUrl = candidate
                            accessKey = key
                            prefs.edit().putString("proxy_url", candidate).putString("app_key", key).apply()
                            showSettings = false
                            error = null
                        }
                    }
                }) { Text("حفظ") }
            },
            dismissButton = {
                if (proxyUrl.isNotBlank()) TextButton(onClick = { showSettings = false }) { Text("إلغاء") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("مساعد ترتيلي", fontWeight = FontWeight.Bold)
                        Text("مدعوم من DeepSeek", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") } },
                actions = {
                    IconButton(onClick = {
                        messages.clear()
                        messages.add(AssistantChatMessage("assistant", "أهلًا بيك. أقدر أساعدك في استخدام ترتيلي وتنظيم وردك، لكن لا أقدّم فتاوى أو إجابات شرعية مولّدة."))
                        error = null
                    }) { Icon(Icons.Default.DeleteOutline, "مسح المحادثة") }
                    IconButton(onClick = { editingUrl = proxyUrl; editingKey = accessKey; showSettings = true }) { Icon(Icons.Default.Settings, "إعدادات الاتصال") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it.take(1500) },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("اكتب رسالتك...") },
                            maxLines = 4,
                            shape = RoundedCornerShape(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        FilledIconButton(
                            onClick = {
                                val text = input.trim()
                                if (text.isNotBlank() && !sending) {
                                    if (proxyUrl.isBlank() || accessKey.isBlank()) {
                                        editingUrl = proxyUrl
                                        editingKey = accessKey
                                        showSettings = true
                                    } else {
                                        input = ""
                                        messages.add(AssistantChatMessage("user", text))
                                        sending = true
                                        error = null
                                        scope.launch {
                                            try {
                                                val history = messages.filter { it.role == "user" || it.role == "assistant" }
                                                    .takeLast(12).map { DeepSeekClient.Message(it.role, it.content) }
                                                val answer = DeepSeekClient.reply(proxyUrl, accessKey, history)
                                                messages.add(AssistantChatMessage("assistant", answer))
                                            } catch (t: Throwable) {
                                                error = t.message ?: "حصل خطأ غير متوقع."
                                            } finally { sending = false }
                                        }
                                    }
                                }
                            },
                            enabled = !sending && input.isNotBlank()
                        ) { Icon(Icons.AutoMirrored.Filled.Send, "إرسال") }
                    }
                    Text("رسائلك تُرسل إلى DeepSeek عبر خادم التطبيق للرد عليها. لا ترسل بيانات شخصية أو حساسة.", modifier = Modifier.padding(top = 4.dp).align(Alignment.CenterHorizontally), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (messages.size == 1) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("إزاي أعمل ختمة؟", "إزاي أستخدم المصحف؟", "فين إعدادات الأذان؟").forEach { prompt ->
                        SuggestionChip(onClick = { input = prompt }, label = { Text(prompt, fontSize = 11.sp) })
                    }
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages) { message ->
                    val mine = message.role == "user"
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.Start else Arrangement.End) {
                        Surface(
                            color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = if (mine) 4.dp else 18.dp, bottomEnd = if (mine) 18.dp else 4.dp),
                            modifier = Modifier.widthIn(max = 320.dp)
                        ) {
                            Text(message.content, Modifier.padding(horizontal = 14.dp, vertical = 11.dp), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (sending) item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp)) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("المساعد بيجهّز الرد...", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
            error?.let { message ->
                Text(message, Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.errorContainer).padding(10.dp), color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 12.sp)
            }
            if (proxyUrl.isBlank() || accessKey.isBlank()) {
                TextButton(onClick = { editingUrl = proxyUrl; editingKey = accessKey; showSettings = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("إعداد اتصال المساعد لأول مرة", color = GoldAccent)
                }
            }
        }
    }
}
