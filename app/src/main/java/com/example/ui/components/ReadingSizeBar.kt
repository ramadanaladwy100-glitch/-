package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.more.ReadingPrefs

/** حجم خط شاشة القراءة (بيتغيّر من نفس الشاشة وبيتخزن على الجهاز). */
@Composable
fun rsp(base: Float): TextUnit = (base * ReadingPrefs.scale).sp

@Composable
fun ReadingSizeBar(modifier: Modifier = Modifier, label: String = "حجم الصفحة") {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { ReadingPrefs.load(ctx) }
    Row(
        modifier = modifier.fillMaxWidth().testTag("reading_size_bar"),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        OutlinedButton(
            onClick = { ReadingPrefs.smaller(ctx) },
            enabled = ReadingPrefs.canSmaller,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
            modifier = Modifier.testTag("reading_size_down")
        ) { Text("أ−", fontSize = 13.sp) }
        Spacer(Modifier.width(6.dp))
        Text("${(ReadingPrefs.scale * 100).toInt()}%", fontSize = 11.sp)
        Spacer(Modifier.width(6.dp))
        OutlinedButton(
            onClick = { ReadingPrefs.bigger(ctx) },
            enabled = ReadingPrefs.canBigger,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
            modifier = Modifier.testTag("reading_size_up")
        ) { Text("أ+", fontSize = 15.sp) }
    }
}
