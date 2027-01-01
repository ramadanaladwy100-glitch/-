package com.example.ui.screens

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.more.*
import com.example.ui.theme.MyApplicationTheme

/**
 * شاشة تخصيص مستقلة لكل ويدجت عند إضافتها أو إعادة تخصيصها من الشاشة الرئيسية (android:configure).
 * تحفظ الإعدادات الخاصة بهذا الـ appWidgetId فقط وتعيد تحديثه فورًا.
 */
class WidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        enableEdgeToEdge()

        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val typeKey = intent?.getStringExtra("type_key") ?: detectTypeKey(appWidgetId)
        val title = when (typeKey) {
            WidgetConfigStore.TYPE_PRAYER_SMALL -> "تخصيص ساعة الصلاة (صغيرة)"
            WidgetConfigStore.TYPE_PRAYER_MEDIUM -> "تخصيص ساعة الصلاة (متوسطة)"
            WidgetConfigStore.TYPE_PRAYER_LARGE -> "تخصيص ساعة الصلاة (كبيرة)"
            WidgetConfigStore.TYPE_AYAH -> "تخصيص ويدجت آية اليوم"
            WidgetConfigStore.TYPE_AZKAR -> "تخصيص ويدجت الأذكار اليومية"
            WidgetConfigStore.TYPE_KHATMA -> "تخصيص ويدجت الورد والختمة"
            else -> "تخصيص الساعة والتاريخ"
        }

        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme {
                    var cfg by remember { mutableStateOf(WidgetConfigStore.load(this, appWidgetId, typeKey)) }
                    @OptIn(ExperimentalMaterial3Api::class)
                    Scaffold(
                        topBar = {
                            TopAppBar(
                                title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
                                navigationIcon = {
                                    IconButton(onClick = { finish() }, modifier = Modifier.testTag("wcfg_cancel")) {
                                        Icon(Icons.Filled.Close, contentDescription = "إلغاء")
                                    }
                                }
                            )
                        },
                        bottomBar = {
                            Surface(tonalElevation = 3.dp) {
                                Button(
                                    onClick = {
                                        WidgetConfigStore.saveForWidget(this, appWidgetId, typeKey, cfg)
                                        updateSingleWidget(appWidgetId, typeKey)
                                        val res = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                        setResult(Activity.RESULT_OK, res)
                                        finish()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .padding(16.dp)
                                        .height(52.dp)
                                        .testTag("wcfg_save")
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("حفظ وتطبيق على الويدجت", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    ) { pad ->
                        Column(
                            Modifier
                                .fillMaxSize()
                                .padding(pad)
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text("معاينة مباشرة", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                            WidgetLivePreviewCard(typeKey = typeKey, cfg = cfg)
                            WidgetDesignGallery(
                                typeKey = typeKey,
                                currentCfg = cfg,
                                appliedDesignId = cfg.designId,
                                onApplyDesign = { designId ->
                                    val updated = WidgetConfigStore.applyDesignPreservingSettings(cfg, designId)
                                    cfg = updated
                                    WidgetConfigStore.saveForWidget(this@WidgetConfigActivity, appWidgetId, typeKey, updated)
                                    updateSingleWidget(appWidgetId, typeKey)
                                    android.widget.Toast.makeText(
                                        this@WidgetConfigActivity,
                                        "تم تطبيق تصميم «${WidgetDesigns.byId(designId).title}» ✓",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp)) {
                                    WidgetCustomizationPanel(typeKey = typeKey, cfg = cfg) { cfg = it }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun detectTypeKey(id: Int): String {
        val info = AppWidgetManager.getInstance(this).getAppWidgetInfo(id)
        val cls = info?.provider?.className ?: ""
        return when {
            cls.endsWith("PrayerClockSmallWidgetProvider") -> WidgetConfigStore.TYPE_PRAYER_SMALL
            cls.endsWith("PrayerClockMediumWidgetProvider") -> WidgetConfigStore.TYPE_PRAYER_MEDIUM
            cls.endsWith("PrayerClockLargeWidgetProvider") -> WidgetConfigStore.TYPE_PRAYER_LARGE
            cls.endsWith("AyahWidgetProvider") -> WidgetConfigStore.TYPE_AYAH
            cls.endsWith("AzkarWidgetProvider") -> WidgetConfigStore.TYPE_AZKAR
            cls.endsWith("KhatmaWidgetProvider") -> WidgetConfigStore.TYPE_KHATMA
            else -> WidgetConfigStore.TYPE_DIGITAL_CLOCK
        }
    }

    private fun updateSingleWidget(id: Int, typeKey: String) {
        val mgr = AppWidgetManager.getInstance(this)
        val views = when (typeKey) {
            WidgetConfigStore.TYPE_PRAYER_SMALL -> PrayerClockSmallWidgetProvider.build(this, id)
            WidgetConfigStore.TYPE_PRAYER_MEDIUM -> PrayerClockMediumWidgetProvider.build(this, id)
            WidgetConfigStore.TYPE_PRAYER_LARGE -> PrayerClockLargeWidgetProvider.build(this, id)
            WidgetConfigStore.TYPE_AYAH -> AyahWidgetProvider.build(this, id)
            WidgetConfigStore.TYPE_AZKAR -> AzkarWidgetProvider.build(this, id)
            WidgetConfigStore.TYPE_KHATMA -> KhatmaWidgetProvider.build(this, id)
            else -> DigitalClockWidgetProvider.build(this, id)
        }
        mgr.updateAppWidget(id, views)
    }
}
