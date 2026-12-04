package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.assistant.KnowledgeIndex
import com.example.ui.theme.EmeraldPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChatMsg(val fromUser: Boolean, val text: String, val hits: List<KnowledgeIndex.Hit> = emptyList())

val ASSISTANT_SUGGESTIONS = listOf("فضل الصبر", "بر الوالدين", "الصدق", "الصلاة", "الرحمة", "التوبة")

fun answerFor(q: String): ChatMsg {
    val hits = KnowledgeIndex.search(q, 6)
    if (hits.isEmpty()) return ChatMsg(false, "مفيش نتيجة موثوقة في المصادر اللي جوه التطبيق لسؤالك، ومش هخمّن ولا أألف إجابة. للأسئلة الشخصية أو الأحكام اسأل أهل العلم. أو جرّب كلمات مفتاحية أبسط، زي: الصبر، الصدق، الوالدين، التوبة.")
    val extra = if (KnowledgeIndex.looksLikeRuling(q)) "\n\nتنبيه: دي نصوص ذات صلة بسؤالك وليست فتوى. للحكم الشرعي اسأل أهل العلم." else ""
    return ChatMsg(false, "دي أقرب النصوص في التطبيق لسؤالك:$extra", hits)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var ready by remember { mutableStateOf(KnowledgeIndex.ready) }
    val msgs = remember { mutableStateListOf(ChatMsg(false, "السلام عليكم! اسألني عن أي موضوع (الصبر، الصلاة، بر الوالدين...) وهجيبلك آيات وأحاديث من التطبيق بمصدرها. مش بألف كلام من عندي، وده مش بديل لسؤال أهل العلم.")) }
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    var buildError by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableStateOf(0) }
    LaunchedEffect(attempt) {
        if (!KnowledgeIndex.ready) {
            buildError = null
            try {
                withContext(Dispatchers.Default) { KnowledgeIndex.build(ctx) }
                ready = true
            } catch (t: Throwable) {
                buildError = "تعذر تجهيز المحتوى (" + t.javaClass.simpleName + "). الموبايل ممكن يكون ذاكرته مليانة. اقفل التطبيقات التانية وجرّب تاني."
            }
        } else ready = true
    }
    fun send(q: String) {
        val t = q.trim(); if (t.isEmpty()) return
        msgs.add(ChatMsg(true, t)); input = ""
        if (!ready) {
            msgs.add(ChatMsg(false, "لسه بجهّز المحتوى (أول مرة بياخد وقت على الموبايلات الضعيفة). استنى ثواني وابعت سؤالك تاني."))
            return
        }
        scope.launch {
            val a = try { withContext(Dispatchers.Default) { answerFor(t) } } catch (e: Throwable) { ChatMsg(false, "حصلت مشكلة أثناء البحث (" + e.javaClass.simpleName + "). جرّب تاني.") }
            msgs.add(a)
            try { listState.animateScrollToItem(msgs.size - 1) } catch (_: Throwable) {}
        }
    }
    Column(Modifier.fillMaxSize()) {
        buildError?.let { e ->
            Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(e, Modifier.weight(1f), fontSize = 12.sp)
                    TextButton(onClick = { attempt++ }) { Text("جرّب تاني") }
                }
            }
        }
        Box(Modifier.weight(1f)) { AssistantContent(msgs, input, ready, { input = it }, ::send, onBack, listState) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantContent(msgs: List<ChatMsg>, input: String, ready: Boolean, onInput: (String) -> Unit, onSend: (String) -> Unit, onBack: () -> Unit, listState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState()) {
    Scaffold(
        topBar = { TopAppBar(title = { Column { Text("المساعد", fontWeight = FontWeight.Bold); Text("بحث في المصادر داخل التطبيق · مش ذكاء اصطناعي ومش فتوى", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) } }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "رجوع") } }) },
        modifier = Modifier.testTag("assistant_screen")
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                items(msgs) { m ->
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (m.fromUser) Alignment.End else Alignment.Start) {
                        Surface(shape = RoundedCornerShape(16.dp), color = if (m.fromUser) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant) {
                            Text(m.text, Modifier.padding(12.dp), color = if (m.fromUser) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        }
                        m.hits.forEach { h ->
                            Spacer(Modifier.height(6.dp))
                            var open by remember { mutableStateOf(false) }
                            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().testTag("assistant_hit")) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("${h.doc.kind.label} · ${h.doc.source}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    val body = h.doc.text
                                    Text(if (open || body.length < 260) body else body.take(260) + "…", fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
                                    if (open && h.doc.extra != null && h.doc.kind == KnowledgeIndex.Kind.QURAN) Text("التفسير الميسر: ${h.doc.extra}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                                    if (body.length >= 260 || h.doc.kind == KnowledgeIndex.Kind.QURAN) TextButton(onClick = { open = !open }) { Text(if (open) "أقل" else "المزيد") }
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ASSISTANT_SUGGESTIONS.forEach { s -> AssistChip(onClick = { onSend(s) }, label = { Text(s) }) }
            }
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = input, onValueChange = onInput, modifier = Modifier.weight(1f).testTag("assistant_input"), placeholder = { Text(if (ready) "اكتب سؤالك..." else "بجهّز المحتوى...") }, singleLine = true)
                IconButton(onClick = { onSend(input) }, enabled = ready) { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال", tint = MaterialTheme.colorScheme.primary) }
            }
        }
    }
}
