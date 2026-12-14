package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.launch

private data class GuideStep(val icon: ImageVector, val title: String, val body: String)

private val GUIDE_STEPS = listOf(
    GuideStep(Icons.Default.MenuBook, "المصحف", "افتح تبويب «القرآن». اسحب بصباعك تقلب الصفحة. اضغط على الصفحة تطلع الأزرار: بحث، علامة، انتقال للعلامة، تفسير، واستماع."),
    GuideStep(Icons.Default.AutoStories, "التفسير", "من أزرار المصحف اضغط «التفسير» — بيروح للمصحف النصي، اضغط على أي آية يظهر تفسيرها."),
    GuideStep(Icons.Default.Bookmark, "علامة الصفحة", "زرار «إضافة علامة» بيحفظ الصفحة اللي انت فيها. علامة واحدة بس، وبتشيلها بنفس الزرار."),
    GuideStep(Icons.Default.CloudDownload, "تنزيل المصحف", "عشان يفتح من غير إنترنت: «المزيد» ← «نزّل المصحف كامل». بيتحمّل مرة واحدة، وبعدها كل الصفحات على الجهاز."),
    GuideStep(Icons.Default.PlayCircle, "التلاوة", "في شريط المصحف السفلي فيه «استماع» لتلاوة الصفحة آية بآية، وتقدر تختار القارئ وتبدأ من آية معينة."),
    GuideStep(Icons.Default.NotificationsActive, "مواقيت الصلاة والأذان", "تبويب «الأذان» فيه مواقيت اليوم، تفعيل الأذان لكل صلاة، واختيار المؤذن. من «شكل مواقيت الصلاة» تختار شكل الكارت وخلفيته."),
    GuideStep(Icons.Default.Favorite, "الأذكار والتسبيح", "تبويب «الأذكار» فيه أذكار الصباح والمساء والتسبيح. تقدر تظبّط تنبيه لكل واحد بوقت تحدده."),
    GuideStep(Icons.Default.Explore, "القبلة", "من شبكة المزايا في الرئيسية اختار «القبلة» — وجّه الموبايل على الأرض ولفه لحد ما السهم يبقى في النص."),
    GuideStep(Icons.Default.CheckCircle, "الختمة ووردك اليومي", "«المزيد» ← «الورد والختمة»: اعمل ختمة بعدد أيام، وشوف ورد النهارده، وعلّم «خلصت» كل يوم."),
    GuideStep(Icons.Default.School, "الحفظ", "«المزيد» ← «حفظ القرآن»: كرر الآية أكتر من مرة وتابع اللي حفظته."),
    GuideStep(Icons.Default.Mic, "صلِّ على النبي والمسجل", "«المزيد» ← «الصلاة على النبي» لتذكير دوري، و«مسجل الصوت» تسجل تلاوتك وتحفظها على تليفونك."),
    GuideStep(Icons.Default.FormatListBulleted, "المكتبة والقراء", "«المزيد» ← «المكتبة» كتب إسلامية بمصادرها، و«كل القراء» للاستماع والتحميل."),
    GuideStep(Icons.Default.Settings, "الإعدادات", "من «المزيد» تختار الثيم، والخطوط (خط التطبيق وخط المصحف)، وخلفية كارت المواقيت، وحجم خط القراءة."),
    GuideStep(Icons.Default.RadioButtonChecked, "نصيحة أخيرة", "كل الأزرار الأساسية تحت في الشريط السفلي. لو ضلّيت، ارجع للدليل ده من «المزيد» ← «دليل الاستخدام».")
)

/**
 * دليل الاستخدام: بيظهر مرة واحدة أول تشغيل، وليه مدخل دائم من «المزيد».
 * كله نصوص وأيقونات جاهزة من غير صور، فمفيش أي وزن على التطبيق.
 */
@Composable
fun GuideScreen(onDone: () -> Unit, showBack: Boolean = false, modifier: Modifier = Modifier) {
    val pagerState = rememberPagerState(pageCount = { GUIDE_STEPS.size })
    val scope = rememberCoroutineScope()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("guide_screen")
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "دليل الاستخدام",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(onClick = onDone, modifier = Modifier.testTag("guide_skip")) {
                    Text(if (showBack) "إغلاق" else "تخطي", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { index ->
                val step = GUIDE_STEPS[index]
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .background(EmeraldPrimary.copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(step.icon, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(44.dp))
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        step.title,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        step.body,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        lineHeight = 24.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "${index + 1} / ${GUIDE_STEPS.size}",
                        fontSize = 12.sp,
                        color = GoldAccent
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage > 0) {
                    TextButton(onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } }) {
                        Text("السابق")
                    }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        val last = pagerState.currentPage == GUIDE_STEPS.size - 1
                        if (last) onDone()
                        else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("guide_next")
                ) {
                    Text(
                        if (pagerState.currentPage == GUIDE_STEPS.size - 1) "تمام، يلا نبدأ" else "التالي",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
