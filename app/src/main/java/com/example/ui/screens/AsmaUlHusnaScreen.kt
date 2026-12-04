package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent

val asmaUlHusna: List<String> = listOf(
    "الله", "الرَّحْمَن", "الرَّحِيم", "الْمَلِك", "الْقُدُّوس", "السَّلَام", "الْمُؤْمِن", "الْمُهَيْمِن",
    "الْعَزِيز", "الْجَبَّار", "الْمُتَكَبِّر", "الْخَالِق", "الْبَارِئ", "الْمُصَوِّر", "الْغَفَّار", "الْقَهَّار",
    "الْوَهَّاب", "الرَّزَّاق", "الْفَتَّاح", "الْعَلِيم", "الْقَابِض", "الْبَاسِط", "الْخَافِض", "الرَّافِع",
    "الْمُعِزّ", "الْمُذِلّ", "السَّمِيع", "الْبَصِير", "الْحَكَم", "الْعَدْل", "اللَّطِيف", "الْخَبِير",
    "الْحَلِيم", "الْعَظِيم", "الْغَفُور", "الشَّكُور", "الْعَلِيّ", "الْكَبِير", "الْحَفِيظ", "الْمُقِيت",
    "الْحَسِيب", "الْجَلِيل", "الْكَرِيم", "الرَّقِيب", "الْمُجِيب", "الْوَاسِع", "الْحَكِيم", "الْوَدُود",
    "الْمَجِيد", "الْبَاعِث", "الشَّهِيد", "الْحَقّ", "الْوَكِيل", "الْقَوِيّ", "الْمَتِين", "الْوَلِيّ",
    "الْحَمِيد", "الْمُحْصِي", "الْمُبْدِئ", "الْمُعِيد", "الْمُحْيِي", "الْمُمِيت", "الْحَيّ", "الْقَيُّوم",
    "الْوَاجِد", "الْمَاجِد", "الْوَاحِد", "الصَّمَد", "الْقَادِر", "الْمُقْتَدِر", "الْمُقَدِّم", "الْمُؤَخِّر",
    "الْأَوَّل", "الْآخِر", "الظَّاهِر", "الْبَاطِن", "الْوَالِي", "الْمُتَعَالِي", "الْبَرّ", "التَّوَّاب",
    "الْمُنْتَقِم", "الْعَفُوّ", "الرَّؤُوف", "مَالِك الْمُلْك", "ذُو الْجَلَالِ وَالْإِكْرَام", "الْمُقْسِط", "الْجَامِع", "الْغَنِيّ",
    "الْمُغْنِي", "الْمَانِع", "الضَّارّ", "النَّافِع", "النُّور", "الْهَادِي", "الْبَدِيع", "الْبَاقِي",
    "الْوَارِث", "الرَّشِيد", "الصَّبُور"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsmaUlHusnaScreen(onClose: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("أسماء الله الحسنى", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "رجوع", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(asmaUlHusna) { index, name ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (index == 0) EmeraldPrimary else MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 16.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (index == 0) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                            color = if (index == 0) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
