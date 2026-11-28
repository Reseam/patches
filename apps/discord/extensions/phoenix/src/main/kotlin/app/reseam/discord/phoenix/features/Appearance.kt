// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Appearance")

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.bridge.Gate
import app.reseam.discord.phoenix.bridge.application
import app.reseam.discord.phoenix.bridge.paletteColors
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
import app.reseam.runtime.Export
import java.io.File

private val COLOR_PROPS = listOf(View::color, View::background, View::tint, View::borderColor, View::activeBackground, View::placeholderColor, View::focusBorderColor)

@Export
fun customThemes(gate: Gate) = gate {
    val theme = File(application.filesDir, "reseam-patches/discord-themes/applied.json").takeIf(File::isFile)?.readText()?.let(::Theme)
        ?: return@gate
    val colors = ThemeColors(theme, application, paletteColors().split(' ').filter(String::isNotEmpty))
    Views.edit(view { }) {
        COLOR_PROPS.forEach { prop -> prop.get(this)?.let(colors::themed)?.let { prop.set(this, it) } }
        (backgroundGradient as? BackgroundGradient.List)?.let { gradient ->
            backgroundGradient = BackgroundGradient.List(gradient.value.map { stop -> colors.themed(stop.toLong())?.toDouble() ?: stop })
        }
        spans = spans?.map { span -> span.apply { color = color?.toLong()?.let(colors::themed)?.toDouble() ?: color } }
    }
}
