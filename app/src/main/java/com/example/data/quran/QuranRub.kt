package com.example.data.quran

/**
 * أرباع الأحزاب: ٢٤٠ ربعًا في المصحف، وصفحة بداية كل ربع في مصحف المدينة (٦٠٤ صفحة).
 * الجدول مستخرج من بيانات الآيات المدمجة في التطبيق (حقل ربع الحزب لكل آية)،
 * وبدايات الأجزاء فيه مطابقة تمامًا لقائمة الأجزاء في QuranDataProvider.
 */
object QuranRub {

    private val startPages = intArrayOf(
        1, 5, 7, 9, 11, 14, 17, 19, 22, 24, 27, 29,
        32, 34, 37, 39, 42, 44, 46, 49, 51, 54, 56, 59,
        62, 64, 67, 69, 72, 74, 77, 79, 82, 84, 87, 89,
        92, 94, 97, 100, 102, 104, 106, 109, 112, 114, 117, 119,
        121, 124, 126, 129, 132, 134, 137, 140, 142, 144, 146, 148,
        151, 154, 156, 158, 162, 164, 167, 170, 173, 175, 177, 179,
        182, 184, 187, 189, 192, 194, 196, 199, 201, 204, 206, 209,
        212, 214, 217, 219, 222, 224, 226, 228, 231, 233, 236, 238,
        242, 244, 247, 249, 252, 254, 256, 259, 262, 264, 267, 270,
        272, 275, 277, 280, 282, 284, 287, 289, 292, 295, 297, 299,
        302, 304, 306, 309, 312, 315, 317, 319, 322, 324, 326, 329,
        332, 334, 336, 339, 342, 344, 347, 350, 352, 354, 356, 359,
        362, 364, 367, 369, 371, 374, 377, 379, 382, 384, 386, 389,
        392, 394, 396, 399, 402, 404, 407, 410, 413, 415, 418, 420,
        422, 425, 426, 429, 431, 433, 436, 439, 442, 444, 446, 449,
        451, 454, 456, 459, 462, 464, 467, 469, 472, 474, 477, 479,
        482, 484, 486, 488, 491, 493, 496, 499, 502, 505, 507, 510,
        513, 515, 517, 519, 522, 524, 526, 529, 531, 534, 536, 539,
        542, 544, 547, 550, 553, 554, 558, 560, 562, 564, 566, 569,
        572, 575, 577, 579, 582, 585, 587, 589, 591, 594, 596, 599,
    )

    private val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun ar(value: Int): String = value.toString().map { c -> if (c in '0'..'9') digits[c - '0'] else c }.joinToString("")

    /** علامة بداية ربع أو حزب أو جزء. */
    data class Mark(
        val quarter: Int,
        val hizb: Int,
        val juz: Int,
        val label: String,
        val note: String
    )

    /** رقم الربع (١..٢٤٠) اللي الصفحة واقعة جواه. */
    fun quarterAtPage(page: Int): Int {
        val p = page.coerceIn(1, 604)
        var q = 1
        for (i in startPages.indices) {
            if (startPages[i] <= p) q = i + 1 else break
        }
        return q
    }

    fun hizbAtPage(page: Int): Int = (quarterAtPage(page) - 1) / 4 + 1

    fun juzAtPage(page: Int): Int = (hizbAtPage(page) + 1) / 2

    /** اسم الربع اللي الصفحة جواه: "ربع الحزب ٢٣" / "نصف الحزب ٢٣" ... */
    fun quarterNameAtPage(page: Int): String {
        val q = quarterAtPage(page)
        val hizb = (q - 1) / 4 + 1
        return when ((q - 1) % 4) {
            0 -> "الحزب " + ar(hizb)
            1 -> "ربع الحزب " + ar(hizb)
            2 -> "نصف الحزب " + ar(hizb)
            else -> "ثلاثة أرباع الحزب " + ar(hizb)
        }
    }

    /** لو الصفحة دي بداية ربع/حزب/جزء ترجّع العلامة، وإلا null. */
    fun markAtPage(page: Int): Mark? {
        val p = page.coerceIn(1, 604)
        val idx = startPages.indexOfFirst { it == p }
        if (idx < 0) return null
        val q = idx + 1
        val hizb = (q - 1) / 4 + 1
        val juz = (hizb + 1) / 2
        val label: String
        val note: String
        when ((q - 1) % 4) {
            0 -> if (hizb % 2 == 1) {
                label = "الجزء " + ar(juz)
                note = "الحزب " + ar(hizb) + " • صفحة " + ar(p)
            } else {
                label = "الحزب " + ar(hizb)
                note = "الجزء " + ar(juz) + " • صفحة " + ar(p)
            }
            1 -> { label = "ربع الحزب " + ar(hizb); note = "الجزء " + ar(juz) + " • صفحة " + ar(p) }
            2 -> { label = "نصف الحزب " + ar(hizb); note = "الجزء " + ar(juz) + " • صفحة " + ar(p) }
            else -> { label = "ثلاثة أرباع الحزب " + ar(hizb); note = "الجزء " + ar(juz) + " • صفحة " + ar(p) }
        }
        return Mark(q, hizb, juz, label, note)
    }

    /** خلية في فهرس الأرباع: اسم الربع وصفحته. */
    data class QuarterRef(val label: String, val page: Int)

    /** صف حزب في الفهرس: بداية الحزب وأرباعه الثلاثة اللي بعده. */
    data class HizbRow(val hizb: Int, val startPage: Int, val quarters: List<QuarterRef>)

    /** بلوك الجزء في الفهرس: بداية الجزء وحزبين، كل حزب بأرباعه. */
    data class JuzBlock(val juz: Int, val startPage: Int, val hizbs: List<HizbRow>)

    /** فهرس كامل: ٣٠ جزء، كل جزء حزبين، وكل حزب بدايته وربعه ونصفه وثلاثة أرباعه. */
    fun juzBlocks(): List<JuzBlock> {
        val blocks = ArrayList<JuzBlock>(30)
        for (juz in 1..30) {
            val hizbs = ArrayList<HizbRow>(2)
            for (h in listOf(2 * juz - 1, 2 * juz)) {
                val q0 = 4 * (h - 1) + 1
                val quarters = listOf(
                    QuarterRef("ربع الحزب " + ar(h), startPages[q0]),
                    QuarterRef("نصف الحزب " + ar(h), startPages[q0 + 1]),
                    QuarterRef("ثلاثة أرباع الحزب " + ar(h), startPages[q0 + 2])
                )
                hizbs.add(HizbRow(h, startPages[q0 - 1], quarters))
            }
            blocks.add(JuzBlock(juz, startPages[8 * (juz - 1)], hizbs))
        }
        return blocks
    }

    private val JUZ_ORDINALS = listOf(
        "الأول", "الثاني", "الثالث", "الرابع", "الخامس", "السادس", "السابع", "الثامن", "التاسع", "العاشر",
        "الحادي عشر", "الثاني عشر", "الثالث عشر", "الرابع عشر", "الخامس عشر", "السادس عشر", "السابع عشر",
        "الثامن عشر", "التاسع عشر", "العشرون", "الحادي والعشرون", "الثاني والعشرون", "الثالث والعشرون",
        "الرابع والعشرون", "الخامس والعشرون", "السادس والعشرون", "السابع والعشرون", "الثامن والعشرون",
        "التاسع والعشرون", "الثلاثون"
    )

    fun juzName(juz: Int): String = "الجزء " + (JUZ_ORDINALS.getOrNull(juz - 1) ?: ar(juz))

    /** هل الصفحة بداية ربع؟ (يستخدمها الاختبار) */
    fun isQuarterStart(page: Int): Boolean = startPages.any { it == page }

    /** صفحات بداية الأرباع (للاختبار). */
    fun pagesSnapshot(): List<Int> = startPages.toList()
}
