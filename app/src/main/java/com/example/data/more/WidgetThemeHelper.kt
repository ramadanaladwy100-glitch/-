package com.example.data.more

import android.content.Context
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/**
 * ألوان موحدة وقابلة للتخصيص لجميع ويدجت ترتيلي على الشاشة الرئيسية.
 * يدعم 4 أنماط: زمردي / داكن إسلامي / فاتح كريمي / قرمزي.
 */
data class WidgetPalette(
    val id: String,
    val title: String,
    val bgColor: Int,
    val surfaceColor: Int,
    val accentColor: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val borderColor: Int
)

object WidgetThemeHelper {
    val EMERALD = WidgetPalette(
        id = DashboardPrefs.WIDGET_THEME_EMERALD,
        title = "زمردي إسلامي",
        bgColor = Color.parseColor("#0A4F40"),
        surfaceColor = Color.parseColor("#0E6250"),
        accentColor = Color.parseColor("#E8B93C"),
        textPrimary = Color.parseColor("#FFFFFF"),
        textSecondary = Color.parseColor("#E8DFC5"),
        borderColor = Color.parseColor("#66E8B93C")
    )

    val DARK = WidgetPalette(
        id = DashboardPrefs.WIDGET_THEME_DARK,
        title = "ليلي أنيق",
        bgColor = Color.parseColor("#0F171A"),
        surfaceColor = Color.parseColor("#18252A"),
        accentColor = Color.parseColor("#55C7A2"),
        textPrimary = Color.parseColor("#F1F5F4"),
        textSecondary = Color.parseColor("#AFC2BD"),
        borderColor = Color.parseColor("#4455C7A2")
    )

    val CREAM = WidgetPalette(
        id = DashboardPrefs.WIDGET_THEME_CREAM,
        title = "كريمي فاتح",
        bgColor = Color.parseColor("#FAF6EE"),
        surfaceColor = Color.parseColor("#ECE4D3"),
        accentColor = Color.parseColor("#1C6F6B"),
        textPrimary = Color.parseColor("#17201F"),
        textSecondary = Color.parseColor("#556664"),
        borderColor = Color.parseColor("#441C6F6B")
    )

    val CRIMSON = WidgetPalette(
        id = DashboardPrefs.WIDGET_THEME_CRIMSON,
        title = "قرمزي عثماني",
        bgColor = Color.parseColor("#5A101C"),
        surfaceColor = Color.parseColor("#751726"),
        accentColor = Color.parseColor("#E8C069"),
        textPrimary = Color.parseColor("#FFF8EE"),
        textSecondary = Color.parseColor("#EAD6C5"),
        borderColor = Color.parseColor("#66E8C069")
    )

    val ALL = listOf(EMERALD, DARK, CREAM, CRIMSON)

    fun current(context: Context): WidgetPalette {
        val id = try {
            context.getSharedPreferences("tarteeli_dashboard", Context.MODE_PRIVATE)
                .getString("widget_theme", DashboardPrefs.WIDGET_THEME_EMERALD)
        } catch (_: Exception) {
            DashboardPrefs.WIDGET_THEME_EMERALD
        }
        return ALL.firstOrNull { it.id == id } ?: EMERALD
    }

    fun bgDrawableRes(palette: WidgetPalette): Int = when (palette.id) {
        DashboardPrefs.WIDGET_THEME_DARK -> com.example.R.drawable.bg_widget_dark
        DashboardPrefs.WIDGET_THEME_CREAM -> com.example.R.drawable.bg_widget_cream
        DashboardPrefs.WIDGET_THEME_CRIMSON -> com.example.R.drawable.bg_widget_crimson
        else -> com.example.R.drawable.bg_widget_emerald
    }

    /** فحص سريع لحالة الاتصال بالإنترنت لإظهار شريط لطيف عند عدم الاتصال */
    fun isOnline(context: Context): Boolean = try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val net = cm?.activeNetwork
        val caps = if (net != null) cm.getNetworkCapabilities(net) else null
        caps != null && (
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            )
    } catch (_: Exception) {
        false
    }
}
