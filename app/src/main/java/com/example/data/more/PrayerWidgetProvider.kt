package com.example.data.more

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.R
import com.example.ui.screens.qiblaBearing
import java.util.Calendar

class PrayerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            val opts = appWidgetManager.getAppWidgetOptions(id)
            appWidgetManager.updateAppWidget(id, build(context, opts))
        }
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle?) {
        appWidgetManager.updateAppWidget(appWidgetId, build(context, newOptions))
    }

    companion object {
        // آية اليوم: تتغير كل يوم (قائمة قصيرة ثابتة تدور مع أيام السنة)
        private val DAILY_VERSES = listOf(
            "إِنَّ مَعَ الْعُسْرِ يُسْرًا (الشرح: 6)",
            "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ (البقرة: 152)",
            "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ (الرعد: 28)",
            "وَقُل رَّبِّ زِدْنِي عِلْمًا (طه: 114)",
            "رَبِّ اشْرَحْ لِي صَدْرِي وَيَسِّرْ لِي أَمْرِي (طه: 25-26)",
            "إِنَّ اللَّهَ مَعَ الصَّابِرِينَ (البقرة: 153)",
            "وَهُوَ مَعَكُمْ أَيْنَ مَا كُنتُمْ (الحديد: 4)",
            "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ (آل عمران: 173)",
            "وَنَحْنُ أَقْرَبُ إِلَيْهِ مِنْ حَبْلِ الْوَرِيدِ (ق: 16)",
            "لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ (الزمر: 53)",
            "وَاصْبِرْ فَإِنَّ اللَّهَ لَا يُضِيعُ أَجْرَ الْمُحْسِنِينَ (هود: 115)",
            "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِينَا عَذَابَ النَّارِ (البقرة: 201)",
            "قُلْ هُوَ اللَّهُ أَحَدٌ (الإخلاص: 1)",
            "وَقُلْ رَبِّ اغْفِرْ وَارْحَمْ وَأَنْتَ خَيْرُ الرَّاحِمِينَ (المؤمنون: 118)",
            "إِنَّا لَنَنصُرُ رُسُلَنَا وَالَّذِينَ آمَنُوا فِي الْحَيَاةِ الدُّنْيَا (غافر: 51)",
            "وَمَا تَوْفِيقِي إِلَّا بِاللَّهِ عَلَيْهِ تَوَكَّلْتُ وَإِلَيْهِ أُنِيبُ (هود: 88)"
        )

        fun refresh(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, PrayerWidgetProvider::class.java))
                for (id in ids) mgr.updateAppWidget(id, build(context, mgr.getAppWidgetOptions(id)))
            } catch (_: Exception) {}
            ClockWidgetProvider.refresh(context)
        }

        private fun hijriToday(context: Context): String {
            return try {
                val adjust = context.getSharedPreferences("tarteeli_more", Context.MODE_PRIVATE).getInt("hijri_adjust", 0)
                val cal = android.icu.util.IslamicCalendar().apply {
                    calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
                    add(android.icu.util.Calendar.DAY_OF_MONTH, adjust)
                }
                val months = HijriUtils.MONTHS_AR
                "${cal.get(android.icu.util.Calendar.DAY_OF_MONTH)} ${months[cal.get(android.icu.util.Calendar.MONTH)]} ${cal.get(android.icu.util.Calendar.YEAR)}هـ"
            } catch (_: Exception) { "" }
        }

        private fun build(context: Context, options: Bundle?): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.widget_prayer)
            val pal = WidgetThemeHelper.current(context)
            v.setInt(R.id.w_root, "setBackgroundResource", WidgetThemeHelper.bgDrawableRes(pal))
            v.setTextColor(R.id.w_title, pal.textSecondary)
            v.setTextColor(R.id.w_hijri, pal.textSecondary)
            v.setTextColor(R.id.w_next, pal.accentColor)
            v.setTextColor(R.id.w_time, pal.textPrimary)
            v.setTextColor(R.id.w_verse, pal.textSecondary)
            v.setTextColor(R.id.w_khatma, pal.textPrimary)
            v.setTextColor(R.id.w_azkar, pal.accentColor)
            v.setTextColor(R.id.w_qibla, pal.textSecondary)
            v.setInt(R.id.w_tasbih, "setBackgroundColor", pal.surfaceColor)
            v.setTextColor(R.id.w_tasbih, pal.accentColor)

            // Resizable: compact height hides the extra rows
            val minHeight = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT) ?: 200
            val expanded = minHeight >= 120
            v.setViewVisibility(R.id.w_times_row, if (expanded) View.VISIBLE else View.GONE)
            v.setViewVisibility(R.id.w_verse, if (expanded) View.VISIBLE else View.GONE)
            v.setViewVisibility(R.id.w_tasbih, if (expanded) View.VISIBLE else View.GONE)
            v.setViewVisibility(R.id.w_khatma, if (expanded) View.VISIBLE else View.GONE)
            v.setViewVisibility(R.id.w_azkar, if (expanded) View.VISIBLE else View.GONE)
            v.setViewVisibility(R.id.w_qibla, if (expanded) View.VISIBLE else View.GONE)

            // Khatma daily plan
            val kh = MoreStore.khatmaSummary(context)
            v.setTextViewText(R.id.w_khatma, if (kh.isBlank()) "📖 ابدأ ختمة من التطبيق" else "📖 $kh")

            // Azkar: morning until 15:00, evening after; shows done state
            val hourNow = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val azKind = if (hourNow < 15) MoreStore.K_MORNING else MoreStore.K_EVENING
            val azName = if (hourNow < 15) "أذكار الصباح" else "أذكار المساء"
            v.setTextViewText(R.id.w_azkar, if (MoreStore.azkarDone(context, azKind)) "✓ $azName تمت" else "🌿 $azName: لا تنسَها")

            // Qibla bearing from saved location
            val loc = MoreStore.savedLocation(context)
            v.setTextViewText(R.id.w_qibla, if (loc == null) "" else "🧭 القبلة ${qiblaBearing(loc.first, loc.second).toInt()}° من الشمال")

            // Hijri date
            v.setTextViewText(R.id.w_hijri, hijriToday(context))

            // Daily verse
            val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            v.setTextViewText(R.id.w_verse, DAILY_VERSES[dayOfYear % DAILY_VERSES.size])

            val times = MoreStore.loadPrayerTimes(context).filter { it.first != "الشروق" }
            if (times.isEmpty()) {
                v.setTextViewText(R.id.w_title, "ترتيلي")
                v.setTextViewText(R.id.w_next, "افتح التطبيق مرة")
                v.setTextViewText(R.id.w_time, "")
            } else {
                val now = Calendar.getInstance()
                val nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
                val nextIdx = times.indexOfFirst { it.second * 60 + it.third > nowMin }.let { if (it < 0) 0 else it }
                val next = times[nextIdx]
                val remain = ((next.second * 60 + next.third) - nowMin).let { if (it <= 0) it + 1440 else it }
                v.setTextViewText(R.id.w_title, "الصلاة القادمة")
                v.setTextViewText(R.id.w_next, next.first)
                v.setTextViewText(R.id.w_time, ClockWidgetProvider.fmt12(next.second, next.third) + String.format(java.util.Locale.ROOT, "  (بعد %d س %d د)", remain / 60, remain % 60))

                // All five times, next one highlighted in accent color
                val ids = listOf(R.id.w_t1, R.id.w_t2, R.id.w_t3, R.id.w_t4, R.id.w_t5)
                for (i in ids.indices) {
                    if (i < times.size) {
                        val t = times[i]
                        v.setTextViewText(ids[i], t.first + "\n" + ClockWidgetProvider.fmt12(t.second, t.third))
                        v.setTextColor(ids[i], if (i == nextIdx) pal.accentColor else pal.textSecondary)
                    } else {
                        v.setTextViewText(ids[i], "")
                    }
                }
            }

            // Root tap: open the app
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?: Intent(context, com.example.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val pi = PendingIntent.getActivity(context, 450, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.w_root, pi)

            // Tasbih shortcut: open the app straight on the Azkar/Tasbeeh tab
            val tasbih = Intent(launch).putExtra("open_tab", "AZKAR")
            val piTasbih = PendingIntent.getActivity(context, 451, tasbih, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.w_tasbih, piTasbih)
            return v
        }
    }
}
