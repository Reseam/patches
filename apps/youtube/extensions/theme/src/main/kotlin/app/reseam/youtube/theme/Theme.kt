// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.youtube.theme

import android.content.Context
import android.graphics.Color
import app.reseam.bundle.identifier
import app.reseam.runtime.ColorValue
import app.reseam.youtube.colors.Background
import app.reseam.youtube.colors.TableColor
import app.reseam.youtube.colors.areColorsReplaced
import app.reseam.youtube.colors.chosen
import app.reseam.youtube.colors.listedColors
import app.reseam.youtube.colors.secondaryText
import app.reseam.youtube.colors.textColors
import app.reseam.youtube.colors.withAlpha
import app.reseam.youtube.controls.isDarkMode
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.settings.ThemeSettings

internal enum class Theme(
    private val id: String,
    val backgroundSetting: Background,
    private val textColor: ColorValue,
    private val stockSecondaryText: Int,
    private val stockShelfGap: Int?,
    private vararg val stockBackgrounds: Int,
) {
    DARK(
        "dark",
        with(ThemeSettings) { Background(materialYou, darkBackground, customDarkBackground, android.R.color.system_neutral1_900) },
        ThemeSettings.darkTextColor,
        0xFFAAAAAA.toInt(),
        null,
        0xFF282828.toInt(),
        0xFF212121.toInt(),
        0xFF181818.toInt(),
        0xFF0F0F0F.toInt(),
        0xFA212121.toInt(),
    ),
    LIGHT(
        "light",
        with(ThemeSettings) { Background(materialYou, lightBackground, customLightBackground, android.R.color.system_neutral1_50) },
        ThemeSettings.lightTextColor,
        0xFF606060.toInt(),
        0xFFF2F2F5.toInt(),
        0xFFFFFFFF.toInt(),
        0xFFF9F9F9.toInt(),
        0xFAFFFFFF.toInt(),
    );

    val chosenText = textColor.chosen

    private val backgroundId by lazy { YouTubeContext.applicationContext.identifier("reseam_theme_${id}_background", "color") }

    // Only a chosen background covers the gap; otherwise the page keeps YouTube's look.
    fun hasBackground(color: Int): Boolean =
        color in stockBackgrounds || (color == stockShelfGap && areColorsReplaced && backgroundSetting.chosen != null)

    fun background(): Int = YouTubeContext.applicationContext.getColor(backgroundId)

    fun backgroundAsOpaqueAs(color: Int): Int = background().withAlpha(Color.alpha(color))

    fun text(stock: Int): Int =
        when {
            chosenText == null -> stock
            stock == textColor.default -> chosenText
            stock == stockSecondaryText -> secondaryText(chosenText)
            else -> stock
        }

    fun changedColors(context: Context): Map<Int, TableColor> =
        listedColors(context, "${id}_background", backgroundSetting.chosen) + textColors(context, id, chosenText)

    companion object {
        val current: Theme?
            get() = YouTubeContext.mainActivity?.let { if (isDarkMode(it)) DARK else LIGHT }
    }
}
