// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PaletteResources")

package app.reseam.discord.themes

import android.content.Context
import app.reseam.runtime.Export
import kotlin.math.abs

internal const val MIDDLE_TONE = 50.0
private val RAW_NAME = Regex("([A-Z_]+?)_\\d+")

// Discord's raw palette color resources, space-separated, which the custom themes patch fills in.
@Export external fun paletteColors(): String

/** The families of Discord's raw colors, each with the raw names it covers, as the RN theme groups them. */
enum class PaletteFamily(val key: String, private vararg val prefixes: String) {
    NEUTRAL("neutral", "NEUTRAL", "PRIMARY", "PLUM", "OPACITY"),
    BRAND("brand", "BLURPLE", "BRAND", "OPACITY_BLURPLE"),
    RED("red", "RED_NEW", "RED", "OPACITY_RED"),
    GREEN("green", "GREEN_NEW", "GREEN", "OPACITY_GREEN"),
    YELLOW("yellow", "YELLOW_NEW", "YELLOW", "OPACITY_YELLOW"),
    BLUE("blue", "BLUE_NEW", "BLUE", "OPACITY_BLUE"),
    ;

    companion object {
        fun of(name: String) = RAW_NAME.matchEntire(name)?.let { match -> entries.find { match.groupValues[1] in it.prefixes } }
    }
}

/** A color of Discord's raw palette and every name it has there, since Phoenix only sends the color. */
class RawColor(val names: List<String>, val family: PaletteFamily, val color: Int) {
    internal val tone = toneOf(color)
}

/**
 * Discord's own raw palette, which it ships as color resources named like the RN theme's raw colors.
 * The patch names them, since resource shrinking leaves gaps in their ids.
 */
class DiscordPalette private constructor(context: Context) {
    private val byRgb: Map<Int, RawColor> = paletteColors().split(' ')
        .mapNotNull { name -> PaletteFamily.of(name.uppercase())?.let { family -> Triple(name.uppercase(), family, context.color(name)) } }
        .sortedBy { (_, family) -> family }
        .groupBy { (_, _, color) -> color and RGB }
        .mapValues { (_, same) -> RawColor(same.map { it.first }, same.first().second, same.first().third) }

    val colors: List<RawColor> = byRgb.values.sortedByDescending(RawColor::tone)

    operator fun get(argb: Int): RawColor? = byRgb[argb and RGB]

    fun themed(argb: Int, theme: ThemeDocument): Int = opaque(this[argb]?.let(theme::recolored) ?: argb)

    fun middleOf(family: PaletteFamily): Int = colors.filter { it.family == family }.minBy { abs(it.tone - MIDDLE_TONE) }.color

    companion object {
        @Volatile private var instance: DiscordPalette? = null

        // Looking up this many resources by name is too slow to repeat for each change to a theme.
        fun of(context: Context): DiscordPalette = instance ?: DiscordPalette(context).also { instance = it }
    }
}

private fun Context.color(name: String) = resources.getColor(resources.getIdentifier(name, "color", packageName), null)
