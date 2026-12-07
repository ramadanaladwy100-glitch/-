package com.example.data.more

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.R
import java.util.Calendar

/** ويدجت آية اليوم: آية ثابتة من المصحف بتتغير كل يوم، بدون إنترنت. */
class AyahWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) appWidgetManager.updateAppWidget(id, build(context))
    }

    companion object {
        private val AYAHS = listOf(
            "إِنَّ اللَّهَ مَعَ الَّذِينَ اتَّقَوا وَّالَّذِينَ هُم مُّحْسِنُونَ" to "النحل: 128",
            "وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ" to "الطلاق: 3",
            "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ" to "الرعد: 28",
            "وَقُل رَّبِّ زِدْنِي عِلْمًا" to "طه: 114",
            "إِنَّ مَعَ الْعُسْرِ يُسْرًا" to "الشرح: 6",
            "وَاصْبِرْ فَإِنَّ اللَّهَ لَا يُضِيعُ أَجْرَ الْمُحْسِنِينَ" to "هود: 115",
            "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ" to "البقرة: 152",
            "وَهُوَ مَعَكُمْ أَيْنَ مَا كُنتُمْ" to "الحديد: 4",
            "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا" to "البقرة: 286",
            "وَأَن لَّيْسَ لِلْإِنسَانِ إِلَّا مَا سَعَىٰ" to "النجم: 39",
            "إِنَّ اللَّهَ يُحِبُّ الْمُتَوَكِّلِينَ" to "آل عمران: 159",
            "وَمَا تَوْفِيقِي إِلَّا بِاللَّهِ عَلَيْهِ تَوَكَّلْتُ وَإِلَيْهِ أُنِيبُ" to "هود: 88",
            "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ" to "البقرة: 201",
            "وَتَعَاوَنُوا عَلَى الْبِرِّ وَالتَّقْوَىٰ" to "المائدة: 2",
            "إِنَّ اللَّهَ يَأْمُرُ بِالْعَدْلِ وَالْإِحْسَانِ" to "النحل: 90",
            "وَأَقِمِ الصَّلَاةَ لِذِكْرِي" to "طه: 14",
            "لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ" to "إبراهيم: 7",
            "وَمَن يَتَّقِ اللَّهَ يَجْعَل لَّهُ مَخْرَجًا" to "الطلاق: 2",
            "إِنَّ الصَّلَاةَ تَنْهَىٰ عَنِ الْفَحْشَاءِ وَالْمُنكَرِ" to "العنكبوت: 45",
            "وَبَشِّرِ الصَّابِرِينَ" to "البقرة: 155",
            "إِنَّ اللَّهَ لَا يُغَيِّرُ مَا بِقَوْمٍ حَتَّىٰ يُغَيِّرُوا مَا بِأَنفُسِهِمْ" to "الرعد: 11",
            "وَمَا خَلَقْتُ الْجِنَّ وَالْإِنسَ إِلَّا لِيَعْبُدُونِ" to "الذاريات: 56",
            "وَاتَّقُوا اللَّهَ وَاعْلَمُوا أَنَّ اللَّهَ مَعَ الْمُتَّقِينَ" to "البقرة: 194",
            "إِنَّ اللَّهَ سَمِيعٌ عَلِيمٌ" to "البقرة: 181",
            "وَلَقَدْ يَسَّرْنَا الْقُرْآنَ لِلذِّكْرِ فَهَلْ مِن مُّدَّكِرٍ" to "القمر: 17",
            "إِنَّ الْحَسَنَاتِ يُذْهِبْنَ السَّيِّئَاتِ" to "هود: 114",
            "وَمَن يُطِعِ اللَّهَ وَرَسُولَهُ فَقَدْ فَازَ فَوْزًا عَظِيمًا" to "الأحزاب: 71",
            "وَهُوَ الْغَفُورُ الرَّحِيمُ" to "الدخان: 42",
            "لَا إِكْرَاهَ فِي الدِّينِ" to "البقرة: 256",
            "وَقُل رَّبِّ اغْفِرْ وَارْحَمْ وَأَنتَ خَيْرُ الرَّاحِمِينَ" to "المؤمنون: 118"
        )

        fun refresh(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, AyahWidgetProvider::class.java))
                for (id in ids) mgr.updateAppWidget(id, build(context))
            } catch (_: Exception) {}
        }

        private fun build(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_ayah)
            val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            val (text, ref) = AYAHS[day % AYAHS.size]
            views.setTextViewText(R.id.w_ayah, "﴿ $text ﴾")
            views.setTextViewText(R.id.w_ref, ref)
            val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
            if (open != null) {
                val pi = PendingIntent.getActivity(context, 620, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                views.setOnClickPendingIntent(R.id.w_root, pi)
            }
            return views
        }
    }
}
