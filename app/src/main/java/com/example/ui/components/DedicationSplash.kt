package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * صفحة الصدقة الجارية: بتظهر لمدة ثانيتين أول ما المصحف يفتح وبعدها المصحف يظهر.
 * الكلام كله زي اللي مكتوب في المصحف الورقي اللي المستخدم بعته، والدعاء بصيغة الجمع (تلات أسماء).
 */
@Composable
fun DedicationSplash(
    modifier: Modifier = Modifier,
    onDone: () -> Unit = {}
) {
    val gold = Color(0xFFD4AF37)
    val cream = Color(0xFFFBF7EC)
    val deep = Color(0xFF0E3B2A)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF07281C), deep, Color(0xFF14503A))))
            .clickable { onDone() }
            .testTag("dedication_splash"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = cream,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(2.dp, gold),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ",
                    color = deep,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(4.dp))

                Surface(
                    color = gold.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, gold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "﴿يَا أَيَّتُهَا النَّفْسُ الْمُطْمَئِنَّةُ ۝ ارْجِعِي إِلَىٰ رَبِّكِ رَاضِيَةً مَّرْضِيَّةً ۝ فَادْخُلِي فِي عِبَادِي ۝ وَادْخُلِي جَنَّتِي﴾",
                            color = Color(0xFF12352A),
                            fontSize = 17.sp,
                            lineHeight = 30.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "صدق الله العظيم",
                            color = deep,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "صدقة جارية على روح",
                    color = Color(0xFF3B3B3B),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "المغفور لهم بإذن الله تعالى",
                    color = Color(0xFF3B3B3B),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(2.dp))

                Text(
                    text = "شفاء رمضان العدوي قويدح",
                    color = deep,
                    fontSize = 22.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("dedication_name_1")
                )
                Text(
                    text = "الحاج رمضان عطيه العدوي",
                    color = deep,
                    fontSize = 22.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("dedication_name_2")
                )
                Text(
                    text = "الحاج عبد الرحمن عطيه العدوي",
                    color = deep,
                    fontSize = 22.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("dedication_name_3")
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "نسألكم الفاتحة والدعاء لهم بالرحمة والمغفرة وأن يسكنهم الله فسيح جناته ويرزقهم شفاعة سيدنا محمد ﷺ",
                    color = Color(0xFF2E2E2E),
                    fontSize = 14.sp,
                    lineHeight = 26.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("dedication_dua")
                )

                Spacer(Modifier.height(4.dp))
            }
        }
    }
}
