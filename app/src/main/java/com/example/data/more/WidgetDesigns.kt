package com.example.data.more

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R

/**
 * أنماط التكوين والزخرفة الهندسية للتصميمات الأصلية الـ 14 لويدجت ترتيلي.
 */
enum class WidgetPattern {
    ROYAL_FILIGREE,
    ANDALUSIAN_ZELLIJ,
    OTTOMAN_CREST,
    MIHRAB_NICHE,
    FAJR_HORIZON,
    GLASS_FROST,
    MARBLE_VEINS,
    GOLD_SUNBURST,
    MANUSCRIPT_ILLUMINATED,
    STAR_CRESCENT,
    CLASSIC_LEDGER,
    MODERN_SPLIT,
    NABAWI_DOME,
    ZEN_MINIMAL
}

enum class WidgetDialStyle {
    SUNBURST,
    SCALLOPED_STAR,
    OTTOMAN_BEZEL,
    ARCH_HALO,
    OPEN_HORIZON,
    GLASS_RING,
    BATON_LUXURY,
    CHRONO_BOLD,
    ASTROLABE,
    CELESTIAL,
    RAILROAD_CLASSIC,
    BAUHAUS_MODERN,
    GREEN_DOME,
    ZEN_HAIRLINE
}

enum class WidgetLayoutMode {
    CENTERED,
    SPLIT_SIDE,
    MIHRAB_ARCH,
    EDITORIAL,
    MINIMAL_BAR
}

/**
 * مواصفة تصميم أصلية كاملة — تختلف في التكوين والخلفية والخط والزخرفة وتخطيط المينا وتوزيع العناصر.
 */
data class WidgetDesignSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val fontRes: Int,
    val isLight: Boolean,
    val bgTop: Int,
    val bgBottom: Int,
    val accent: Int,
    val accentSecondary: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val cardColor: Int,
    val cardNextBg: Int,
    val border: Int,
    val secondHandColor: Int,
    val pattern: WidgetPattern,
    val dialStyle: WidgetDialStyle,
    val layoutMode: WidgetLayoutMode,
    val photoHintRes: Int? = null
)

/**
 * مكتبة تصميمات ترتيلي الأصلية — 14 تصميمًا مختلفًا فعليًا في الهوية البصرية والخطوط والتكوين.
 */
object WidgetDesigns {
    const val ID_ROYAL = "royal"
    const val ID_ANDALUSIAN = "andalusian"
    const val ID_OTTOMAN = "ottoman"
    const val ID_MIHRAB = "mihrab"
    const val ID_FAJR = "fajr"
    const val ID_GLASS = "glass"
    const val ID_MARBLE = "marble"
    const val ID_GOLD = "gold"
    const val ID_MANUSCRIPT = "manuscript"
    const val ID_STAR_CRESCENT = "star_crescent"
    const val ID_CLASSIC = "classic"
    const val ID_MODERN = "modern"
    const val ID_NABAWI = "nabawi"
    const val ID_ZEN_NIGHT = "zen_night"

    val ALL: List<WidgetDesignSpec> = listOf(
        WidgetDesignSpec(
            id = ID_ROYAL,
            title = "الملكي",
            subtitle = "زمرد عميق بإطار مذهّب مزدوج وزخارف معيّنات ملكية وخط أميري",
            fontRes = R.font.amiri,
            isLight = false,
            bgTop = Color.parseColor("#0D5C4A"),
            bgBottom = Color.parseColor("#04231C"),
            accent = Color.parseColor("#F0C85C"),
            accentSecondary = Color.parseColor("#C99A2E"),
            textPrimary = Color.parseColor("#FFFDF5"),
            textSecondary = Color.parseColor("#D4E4DA"),
            cardColor = Color.parseColor("#66052F25"),
            cardNextBg = Color.parseColor("#CC146652"),
            border = Color.parseColor("#CCF0C85C"),
            secondHandColor = Color.parseColor("#E05A52"),
            pattern = WidgetPattern.ROYAL_FILIGREE,
            dialStyle = WidgetDialStyle.SUNBURST,
            layoutMode = WidgetLayoutMode.CENTERED,
            photoHintRes = R.drawable.tarteeli_clock_bg
        ),
        WidgetDesignSpec(
            id = ID_ANDALUSIAN,
            title = "الأندلسي",
            subtitle = "أقواس حدوة الفرس وزليج هندسي بلون النيلي والفخار الدافئ وخط الرقعة",
            fontRes = R.font.aref_ruqaa,
            isLight = false,
            bgTop = Color.parseColor("#2A3B6E"),
            bgBottom = Color.parseColor("#181D3A"),
            accent = Color.parseColor("#E9A86B"),
            accentSecondary = Color.parseColor("#54A8A4"),
            textPrimary = Color.parseColor("#FFF7EC"),
            textSecondary = Color.parseColor("#DFCEBC"),
            cardColor = Color.parseColor("#70152142"),
            cardNextBg = Color.parseColor("#CC7C3F2C"),
            border = Color.parseColor("#CCE9A86B"),
            secondHandColor = Color.parseColor("#54C4BA"),
            pattern = WidgetPattern.ANDALUSIAN_ZELLIJ,
            dialStyle = WidgetDialStyle.SCALLOPED_STAR,
            layoutMode = WidgetLayoutMode.MIHRAB_ARCH
        ),
        WidgetDesignSpec(
            id = ID_OTTOMAN,
            title = "العثماني",
            subtitle = "عنّابي إمبراطوري بزخارف قبة عثمانية وحواف إزنيق وخط شهرزاد",
            fontRes = R.font.scheherazade_new,
            isLight = false,
            bgTop = Color.parseColor("#69192B"),
            bgBottom = Color.parseColor("#280811"),
            accent = Color.parseColor("#F1C974"),
            accentSecondary = Color.parseColor("#C74B5B"),
            textPrimary = Color.parseColor("#FFF8EE"),
            textSecondary = Color.parseColor("#EBD4C8"),
            cardColor = Color.parseColor("#703B0B17"),
            cardNextBg = Color.parseColor("#CC8B243B"),
            border = Color.parseColor("#CCF1C974"),
            secondHandColor = Color.parseColor("#FFD27D"),
            pattern = WidgetPattern.OTTOMAN_CREST,
            dialStyle = WidgetDialStyle.OTTOMAN_BEZEL,
            layoutMode = WidgetLayoutMode.EDITORIAL,
            photoHintRes = R.drawable.tarteeli_clock_bg_crimson
        ),
        WidgetDesignSpec(
            id = ID_MIHRAB,
            title = "المحراب",
            subtitle = "قوس محراب معماري بارز وفوانيس معلّقة بدرجات الفيروزي والرملي",
            fontRes = R.font.amiri,
            isLight = false,
            bgTop = Color.parseColor("#0F4A56"),
            bgBottom = Color.parseColor("#08242C"),
            accent = Color.parseColor("#E9C67A"),
            accentSecondary = Color.parseColor("#3B8D99"),
            textPrimary = Color.parseColor("#FBF5E6"),
            textSecondary = Color.parseColor("#C9DFE3"),
            cardColor = Color.parseColor("#6B0A2E38"),
            cardNextBg = Color.parseColor("#CC1B6573"),
            border = Color.parseColor("#CCE9C67A"),
            secondHandColor = Color.parseColor("#E8925A"),
            pattern = WidgetPattern.MIHRAB_NICHE,
            dialStyle = WidgetDialStyle.ARCH_HALO,
            layoutMode = WidgetLayoutMode.MIHRAB_ARCH,
            photoHintRes = R.drawable.tv_mosque_bg
        ),
        WidgetDesignSpec(
            id = ID_FAJR,
            title = "الفجر",
            subtitle = "تدرّج أفق الشروق من البنفسجي الداكن إلى العنبر الوردي بخط نوتو نسخ",
            fontRes = R.font.noto_naskh,
            isLight = false,
            bgTop = Color.parseColor("#2A2F63"),
            bgBottom = Color.parseColor("#9A5B5F"),
            accent = Color.parseColor("#FFD58C"),
            accentSecondary = Color.parseColor("#F59E84"),
            textPrimary = Color.parseColor("#FFFBF4"),
            textSecondary = Color.parseColor("#F4DED6"),
            cardColor = Color.parseColor("#55202448"),
            cardNextBg = Color.parseColor("#CC8B4B55"),
            border = Color.parseColor("#BBFFD58C"),
            secondHandColor = Color.parseColor("#FFE09E"),
            pattern = WidgetPattern.FAJR_HORIZON,
            dialStyle = WidgetDialStyle.OPEN_HORIZON,
            layoutMode = WidgetLayoutMode.MINIMAL_BAR
        ),
        WidgetDesignSpec(
            id = ID_GLASS,
            title = "الزجاجي",
            subtitle = "تأثير زجاج مصنفر حديث بلمعة ضوئية مائلة وإطار رقيق وخط كايرو",
            fontRes = R.font.cairo,
            isLight = false,
            bgTop = Color.parseColor("#22425E"),
            bgBottom = Color.parseColor("#112132"),
            accent = Color.parseColor("#93E1FF"),
            accentSecondary = Color.parseColor("#FFFFFF"),
            textPrimary = Color.parseColor("#FFFFFF"),
            textSecondary = Color.parseColor("#D4EAF7"),
            cardColor = Color.parseColor("#44FFFFFF"),
            cardNextBg = Color.parseColor("#6656C8F5"),
            border = Color.parseColor("#AAFFFFFF"),
            secondHandColor = Color.parseColor("#7CE4FF"),
            pattern = WidgetPattern.GLASS_FROST,
            dialStyle = WidgetDialStyle.GLASS_RING,
            layoutMode = WidgetLayoutMode.SPLIT_SIDE
        ),
        WidgetDesignSpec(
            id = ID_MARBLE,
            title = "الرخامي",
            subtitle = "رخام أبيض عاجي معرّق بالذهب والرمادي الفاتح بأرقام داكنة فخمة",
            fontRes = R.font.amiri,
            isLight = true,
            bgTop = Color.parseColor("#FBF8F1"),
            bgBottom = Color.parseColor("#EAE2D3"),
            accent = Color.parseColor("#A87F24"),
            accentSecondary = Color.parseColor("#145C50"),
            textPrimary = Color.parseColor("#1B2B27"),
            textSecondary = Color.parseColor("#546661"),
            cardColor = Color.parseColor("#C8FFFFFF"),
            cardNextBg = Color.parseColor("#E6F1E2BF"),
            border = Color.parseColor("#99A87F24"),
            secondHandColor = Color.parseColor("#A83838"),
            pattern = WidgetPattern.MARBLE_VEINS,
            dialStyle = WidgetDialStyle.BATON_LUXURY,
            layoutMode = WidgetLayoutMode.CENTERED
        ),
        WidgetDesignSpec(
            id = ID_GOLD,
            title = "الذهبي",
            subtitle = "أسود فحمي مع أشعة ذهبية هندسية وزوايا مشطوفة وخط ريم كوفي",
            fontRes = R.font.reem_kufi,
            isLight = false,
            bgTop = Color.parseColor("#1D1810"),
            bgBottom = Color.parseColor("#0A0907"),
            accent = Color.parseColor("#F5CF6B"),
            accentSecondary = Color.parseColor("#C2942A"),
            textPrimary = Color.parseColor("#FFF6DE"),
            textSecondary = Color.parseColor("#CFC19E"),
            cardColor = Color.parseColor("#8017130C"),
            cardNextBg = Color.parseColor("#CC3D3016"),
            border = Color.parseColor("#DDF5CF6B"),
            secondHandColor = Color.parseColor("#F5CF6B"),
            pattern = WidgetPattern.GOLD_SUNBURST,
            dialStyle = WidgetDialStyle.CHRONO_BOLD,
            layoutMode = WidgetLayoutMode.SPLIT_SIDE
        ),
        WidgetDesignSpec(
            id = ID_MANUSCRIPT,
            title = "المخطوطات الإسلامية",
            subtitle = "رقّ قديم دافئ بحواشٍ مذهّبة وشمسات زاوية مستوحاة من المصاحف التراثية",
            fontRes = R.font.scheherazade_new,
            isLight = true,
            bgTop = Color.parseColor("#F3E5C8"),
            bgBottom = Color.parseColor("#DCC496"),
            accent = Color.parseColor("#7D4B1E"),
            accentSecondary = Color.parseColor("#1B5A4F"),
            textPrimary = Color.parseColor("#2A1D12"),
            textSecondary = Color.parseColor("#5C432B"),
            cardColor = Color.parseColor("#99FAF0DC"),
            cardNextBg = Color.parseColor("#CCE3C794"),
            border = Color.parseColor("#AA7D4B1E"),
            secondHandColor = Color.parseColor("#8B2828"),
            pattern = WidgetPattern.MANUSCRIPT_ILLUMINATED,
            dialStyle = WidgetDialStyle.ASTROLABE,
            layoutMode = WidgetLayoutMode.EDITORIAL
        ),
        WidgetDesignSpec(
            id = ID_STAR_CRESCENT,
            title = "النجوم والهلال",
            subtitle = "سماء ليلية مرصّعة بالنجوم وهلال ذهبي هندسي رشيق وخط ريم كوفي",
            fontRes = R.font.reem_kufi,
            isLight = false,
            bgTop = Color.parseColor("#102042"),
            bgBottom = Color.parseColor("#060D1E"),
            accent = Color.parseColor("#F6D67B"),
            accentSecondary = Color.parseColor("#8AB8FF"),
            textPrimary = Color.parseColor("#F5F8FF"),
            textSecondary = Color.parseColor("#BAC9E5"),
            cardColor = Color.parseColor("#700B1730"),
            cardNextBg = Color.parseColor("#CC1D386B"),
            border = Color.parseColor("#BBF6D67B"),
            secondHandColor = Color.parseColor("#8AB8FF"),
            pattern = WidgetPattern.STAR_CRESCENT,
            dialStyle = WidgetDialStyle.CELESTIAL,
            layoutMode = WidgetLayoutMode.CENTERED
        ),
        WidgetDesignSpec(
            id = ID_CLASSIC,
            title = "الكلاسيكي",
            subtitle = "زيتوني كلاسيكي هادئ بخطوط تقسيم متزنة ومينا سكة دقائق تقليدي",
            fontRes = R.font.noto_naskh,
            isLight = false,
            bgTop = Color.parseColor("#213D32"),
            bgBottom = Color.parseColor("#10211A"),
            accent = Color.parseColor("#E3C88B"),
            accentSecondary = Color.parseColor("#9CC2A8"),
            textPrimary = Color.parseColor("#F7F3E8"),
            textSecondary = Color.parseColor("#C7D4CA"),
            cardColor = Color.parseColor("#6613261F"),
            cardNextBg = Color.parseColor("#CC2B5041"),
            border = Color.parseColor("#99E3C88B"),
            secondHandColor = Color.parseColor("#D96B52"),
            pattern = WidgetPattern.CLASSIC_LEDGER,
            dialStyle = WidgetDialStyle.RAILROAD_CLASSIC,
            layoutMode = WidgetLayoutMode.CENTERED
        ),
        WidgetDesignSpec(
            id = ID_MODERN,
            title = "العصري",
            subtitle = "تخطيط هندسي غير متماثل بشريط جانبي نعناعي جريء وخط كايرو نظيف",
            fontRes = R.font.cairo,
            isLight = false,
            bgTop = Color.parseColor("#1E262E"),
            bgBottom = Color.parseColor("#12171D"),
            accent = Color.parseColor("#2DD4BF"),
            accentSecondary = Color.parseColor("#38BDF8"),
            textPrimary = Color.parseColor("#F8FAFC"),
            textSecondary = Color.parseColor("#A7B5C4"),
            cardColor = Color.parseColor("#7526313C"),
            cardNextBg = Color.parseColor("#CC115E59"),
            border = Color.parseColor("#882DD4BF"),
            secondHandColor = Color.parseColor("#2DD4BF"),
            pattern = WidgetPattern.MODERN_SPLIT,
            dialStyle = WidgetDialStyle.BAUHAUS_MODERN,
            layoutMode = WidgetLayoutMode.SPLIT_SIDE
        ),
        WidgetDesignSpec(
            id = ID_NABAWI,
            title = "المسجد النبوي",
            subtitle = "إيحاء القبة الخضراء وأعمدة الرخام المضاءة بالذهب وخط أميري أصيل",
            fontRes = R.font.amiri,
            isLight = false,
            bgTop = Color.parseColor("#125B41"),
            bgBottom = Color.parseColor("#08291E"),
            accent = Color.parseColor("#F2D078"),
            accentSecondary = Color.parseColor("#E6F2EC"),
            textPrimary = Color.parseColor("#FFFDF6"),
            textSecondary = Color.parseColor("#CFE3D9"),
            cardColor = Color.parseColor("#700A3526"),
            cardNextBg = Color.parseColor("#CC1A7253"),
            border = Color.parseColor("#CCF2D078"),
            secondHandColor = Color.parseColor("#F2D078"),
            pattern = WidgetPattern.NABAWI_DOME,
            dialStyle = WidgetDialStyle.GREEN_DOME,
            layoutMode = WidgetLayoutMode.MIHRAB_ARCH,
            photoHintRes = R.drawable.bg_madinah
        ),
        WidgetDesignSpec(
            id = ID_ZEN_NIGHT,
            title = "الليلي الصامت",
            subtitle = "أسود نقي موفّر للطاقة لشاشات OLED مع خط ذهبي رفيع وسكون تام",
            fontRes = R.font.cairo,
            isLight = false,
            bgTop = Color.parseColor("#090B0E"),
            bgBottom = Color.parseColor("#020304"),
            accent = Color.parseColor("#D8B86C"),
            accentSecondary = Color.parseColor("#6E7781"),
            textPrimary = Color.parseColor("#EAECEF"),
            textSecondary = Color.parseColor("#8B949E"),
            cardColor = Color.parseColor("#5512161B"),
            cardNextBg = Color.parseColor("#99242016"),
            border = Color.parseColor("#66D8B86C"),
            secondHandColor = Color.parseColor("#D8B86C"),
            pattern = WidgetPattern.ZEN_MINIMAL,
            dialStyle = WidgetDialStyle.ZEN_HAIRLINE,
            layoutMode = WidgetLayoutMode.MINIMAL_BAR
        )
    )

    fun byId(id: String?): WidgetDesignSpec =
        ALL.firstOrNull { it.id == id } ?: ALL.first()

    fun indexOf(id: String?): Int {
        val idx = ALL.indexOfFirst { it.id == id }
        return if (idx >= 0) idx else 0
    }

    fun typeface(context: Context, design: WidgetDesignSpec, bold: Boolean = false): Typeface {
        return try {
            val base = ResourcesCompat.getFont(context, design.fontRes)
            if (base != null) Typeface.create(base, if (bold) Typeface.BOLD else Typeface.NORMAL)
            else if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        } catch (_: Throwable) {
            if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
    }

    fun toColorSpec(design: WidgetDesignSpec): WidgetColorSpec = WidgetColorSpec(
        id = design.id,
        title = design.title,
        bgTop = design.bgTop,
        bgBottom = design.bgBottom,
        cardColor = design.cardColor,
        cardNextBg = design.cardNextBg,
        accent = design.accent,
        textPrimary = design.textPrimary,
        textSecondary = design.textSecondary,
        border = design.border,
        isLight = design.isLight
    )
}
