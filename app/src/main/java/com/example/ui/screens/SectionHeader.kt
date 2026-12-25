package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.GoldAccent

/**
 * رأس القسم بنفس عائلة الخلفيات العثمانية (أخضر داكن + ذهبي + زخرفة هندسية)،
 * عشان المكتبة وقصص الأنبياء يبقوا بنفس هوية الخلفيات.
 */
@Composable
fun SectionHeaderBanner(
    title: String,
    subtitle: String,
    @androidx.annotation.DrawableRes image: Int,
    modifier: Modifier = Modifier,
    testTag: String = "section_header"
) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .height(118.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, GoldAccent.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
            .testTag(testTag)
    ) {
        Image(
            painter = androidx.compose.ui.res.painterResource(image),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x44000000), Color(0x99000000))
                    )
                )
        )
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                title,
                color = Color(0xFFF6E7A0),
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                color = Color(0xFFEADFC0),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
