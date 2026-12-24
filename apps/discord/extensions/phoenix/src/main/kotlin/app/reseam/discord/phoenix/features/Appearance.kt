// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Appearance")

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.WireValue
import app.reseam.discord.phoenix.bridge.Gate
import app.reseam.discord.phoenix.bridge.application
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.ViewProps.BackgroundGradient
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.activeBackground
import app.reseam.discord.phoenix.ui.background
import app.reseam.discord.phoenix.ui.backgroundGradient
import app.reseam.discord.phoenix.ui.borderColor
import app.reseam.discord.phoenix.ui.color
import app.reseam.discord.phoenix.ui.focusBorderColor
import app.reseam.discord.phoenix.ui.placeholderColor
import app.reseam.discord.phoenix.ui.spans
import app.reseam.discord.phoenix.ui.tint
import app.reseam.discord.phoenix.ui.view
import app.reseam.discord.themes.AppliedTheme
import app.reseam.discord.themes.DiscordPalette
import app.reseam.discord.themes.ThemeColors
import app.reseam.runtime.Export

private val COLOR_PROPS = listOf(View::color, View::background, View::tint, View::borderColor, View::activeBackground, View::placeholderColor, View::focusBorderColor)

private const val WORKLET = "worklet"
private const val OPAQUE = 0xFF
private const val UNSET = -1

@Volatile private var colors: ThemeColors? = null

@Export
fun customThemes(gate: Gate) = gate {
    AppliedTheme.follow(application) { theme ->
        colors = theme?.let { ThemeColors(it, DiscordPalette.of(application)) }
        Views.refresh()
    }
    Views.edit(view { }) {
        val colors = colors ?: return@edit
        COLOR_PROPS.forEach { prop -> prop.get(this)?.let(colors::themed)?.let { prop.set(this, it) } }
        (backgroundGradient as? BackgroundGradient.List)?.let { gradient ->
            backgroundGradient = BackgroundGradient.List(gradient.value.map { stop -> colors.themed(stop.toLong())?.toDouble() ?: stop })
        }
        (prop(WORKLET) as? WireValue.Words)?.let { worklet -> colors.themed(worklet).takeIf { it != worklet }?.let { set(WORKLET, it) } }
        spans = spans?.map { span -> span.apply { color = color?.toLong()?.let(colors::themed)?.toDouble() ?: color } }
    }
    addThemesRow()
}

// A pressable view's worklet draws its colors at rest and pressed over its props. Among its words, only an opaque
// color can't be a number of another kind, except white, which is also the word for an unset one.
private fun ThemeColors.themed(worklet: WireValue.Words) = WireValue.Words(
    IntArray(worklet.words.size) { index ->
        val word = worklet.words[index]
        if (word ushr 24 == OPAQUE && word != UNSET) themed(word.toLong())?.toInt() ?: word else word
    },
)
