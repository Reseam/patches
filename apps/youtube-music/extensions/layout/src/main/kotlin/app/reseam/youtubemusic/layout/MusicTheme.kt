// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("MusicTheme")

package app.reseam.youtubemusic.layout

import android.app.Application
import android.graphics.Color
import android.view.View
import app.reseam.bundle.identifier
import app.reseam.runtime.Export
import app.reseam.youtube.colors.Background
import app.reseam.youtube.colors.LikeAnimation
import app.reseam.youtube.colors.applyColors
import app.reseam.youtube.colors.areColorsReplaced
import app.reseam.youtube.colors.chosen
import app.reseam.youtube.colors.listedColors
import app.reseam.youtube.colors.playerButtonColors
import app.reseam.youtube.colors.recolorFade
import app.reseam.youtube.colors.secondaryText
import app.reseam.youtube.colors.solid
import app.reseam.youtube.colors.textColors
import app.reseam.youtube.colors.withAlpha
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtubemusic.settings.ThemeSettings

private val STOCK_BACKGROUNDS = setOf(0xFF000000.toInt(), 0xFF030303.toInt())
private val STOCK_TEXT = setOf(0xFFFFFFFF.toInt(), 0xFFFFFFFE.toInt(), 0xFFF1F1F1.toInt())
private const val STOCK_SECONDARY_TEXT = 0xFFAAAAAA.toInt()

private val background = with(ThemeSettings) { Background(materialYou, background, customBackground, android.R.color.system_neutral1_900) }
private val chosenText = ThemeSettings.textColor.chosen
private val backgroundId by lazy { YouTubeContext.applicationContext.identifier("reseam_theme_dark_background", "color") }

@Export
fun init(application: Application) =
    applyColors(
        application,
        listedColors(application, "dark_background", background.chosen) +
            textColors(application, "dark", chosenText) +
            playerButtonColors(application, ThemeSettings.playerButtonColor.chosen),
    )

@Export fun paintColor(original: Int): Int = backgroundFor(original) ?: original

@Export fun gradient(colors: IntArray, positions: FloatArray?): IntArray = recolorFade(colors, ::backgroundFor)

private fun backgroundFor(color: Int): Int? = if (color in STOCK_BACKGROUNDS) YouTubeContext.applicationContext.getColor(backgroundId) else null

@Export
fun textColor(original: Int): Int =
    when {
        chosenText == null || !areColorsReplaced -> original
        original.solid in STOCK_TEXT -> chosenText.withAlpha(Color.alpha(original))
        original == STOCK_SECONDARY_TEXT -> secondaryText(chosenText)
        else -> original
    }

@Export
fun colorLikeAnimation(view: View, animation: Any) {
    if (areColorsReplaced && chosenText != null) LikeAnimation.color(view, animation, chosenText)
}

@Export fun showsBackgrounds(): Boolean = background.showsChoice

@Export fun showsCustomBackground(): Boolean = background.showsCustom
