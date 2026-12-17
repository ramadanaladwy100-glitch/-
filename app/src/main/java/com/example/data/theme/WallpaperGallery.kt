package com.example.data.theme

import androidx.annotation.DrawableRes
import com.example.R

/** معرض الخلفيات المدمج: ٣٠ خلفية في ست ستايلات. */
object WallpaperGallery {
    data class Style(val key: String, val title: String)
    data class Item(val id: String, val style: String, @DrawableRes val res: Int)

    val styles = listOf(
        Style("ivory", "فاتح وفرشاة مائية"),
        Style("sea", "بحر أزرق"),
        Style("sky", "سما ضبابية"),
        Style("sunset", "غروب دافئ"),
        Style("sil", "ظلال وشخصيات"),
        Style("type", "تايبوجرافي فاخر"),
        Style("mine", "من صورك"),
    )

    val items: List<Item> = listOf(
        Item("g:wall_ivory_01", "ivory", R.drawable.wall_ivory_01),
        Item("g:wall_ivory_02", "ivory", R.drawable.wall_ivory_02),
        Item("g:wall_ivory_03", "ivory", R.drawable.wall_ivory_03),
        Item("g:wall_ivory_04", "ivory", R.drawable.wall_ivory_04),
        Item("g:wall_ivory_05", "ivory", R.drawable.wall_ivory_05),
        Item("g:wall_sea_01", "sea", R.drawable.wall_sea_01),
        Item("g:wall_sea_02", "sea", R.drawable.wall_sea_02),
        Item("g:wall_sea_03", "sea", R.drawable.wall_sea_03),
        Item("g:wall_sea_04", "sea", R.drawable.wall_sea_04),
        Item("g:wall_sea_05", "sea", R.drawable.wall_sea_05),
        Item("g:wall_sil_01", "sil", R.drawable.wall_sil_01),
        Item("g:wall_sil_02", "sil", R.drawable.wall_sil_02),
        Item("g:wall_sil_03", "sil", R.drawable.wall_sil_03),
        Item("g:wall_sil_04", "sil", R.drawable.wall_sil_04),
        Item("g:wall_sil_05", "sil", R.drawable.wall_sil_05),
        Item("g:wall_sky_01", "sky", R.drawable.wall_sky_01),
        Item("g:wall_sky_02", "sky", R.drawable.wall_sky_02),
        Item("g:wall_sky_03", "sky", R.drawable.wall_sky_03),
        Item("g:wall_sky_04", "sky", R.drawable.wall_sky_04),
        Item("g:wall_sky_05", "sky", R.drawable.wall_sky_05),
        Item("g:wall_sunset_01", "sunset", R.drawable.wall_sunset_01),
        Item("g:wall_sunset_02", "sunset", R.drawable.wall_sunset_02),
        Item("g:wall_sunset_03", "sunset", R.drawable.wall_sunset_03),
        Item("g:wall_sunset_04", "sunset", R.drawable.wall_sunset_04),
        Item("g:wall_sunset_05", "sunset", R.drawable.wall_sunset_05),
        Item("g:wall_type_01", "type", R.drawable.wall_type_01),
        Item("g:wall_type_02", "type", R.drawable.wall_type_02),
        Item("g:wall_type_03", "type", R.drawable.wall_type_03),
        Item("g:wall_type_04", "type", R.drawable.wall_type_04),
        Item("g:wall_type_05", "type", R.drawable.wall_type_05),
        Item("g:wall_mine_01", "mine", R.drawable.wall_mine_01),
        Item("g:wall_mine_02", "mine", R.drawable.wall_mine_02),
        Item("g:wall_mine_03", "mine", R.drawable.wall_mine_03),
        Item("g:wall_mine_04", "mine", R.drawable.wall_mine_04),
    )

    fun find(id: String): Item? = items.firstOrNull { it.id == id }
    fun byStyle(style: String): List<Item> = items.filter { it.style == style }
}
