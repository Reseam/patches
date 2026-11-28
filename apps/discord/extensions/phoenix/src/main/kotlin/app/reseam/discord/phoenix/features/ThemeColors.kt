// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import android.content.Context
import app.reseam.discord.phoenix.opaque
import kotlin.math.cbrt
import kotlin.math.pow
import org.json.JSONObject

// Discord's raw color families each theme palette recolors, as the RN theme names them.
private val PALETTE_FAMILIES = mapOf(
    "neutral" to listOf("NEUTRAL", "PRIMARY", "PLUM", "OPACITY"),
    "brand" to listOf("BLURPLE", "BRAND", "OPACITY_BLURPLE"),
    "red" to listOf("RED_NEW", "RED", "OPACITY_RED"),
    "green" to listOf("GREEN_NEW", "GREEN", "OPACITY_GREEN"),
    "yellow" to listOf("YELLOW_NEW", "YELLOW", "OPACITY_YELLOW"),
    "blue" to listOf("BLUE_NEW", "BLUE", "OPACITY_BLUE"),
)
private val RAW_NAME = Regex("^([a-z_]+?)_(\\d+)$")
private const val RGB = 0xFFFFFF

/** A theme file's palettes and raw colors, as ARGB. */
internal class Theme(json: String) {
    private val document = JSONObject(json)
    val palettes: Map<String, List<Pair<Double, Int>>> = document.optJSONObject("palettes")?.let { palettes ->
        palettes.keys().asSequence().associateWith { key ->
            val stops = palettes.getJSONObject(key)
            stops.keys().asSequence().map { it.toDouble() to parseColor(stops.getString(it)) }.sortedBy { it.first }.toList()
        }
    }.orEmpty()
    val raw: Map<String, Int> = document.optJSONObject("raw")?.let { raw -> raw.keys().asSequence().associateWith { parseColor(raw.getString(it)) } }.orEmpty()
}

/**
 * Discord's own raw palette, which it ships as color resources named like the RN theme's raw colors
 * ([palette] names them, since resource shrinking leaves gaps in their ids), recolored the way the
 * RN theme recolors them: a raw color the theme names, else its family's palette at the raw color's tone.
 */
internal class ThemeColors(theme: Theme, app: Context, palette: List<String>) {
    private val byRgb = HashMap<Int, Int>()

    init {
        val families = PALETTE_FAMILIES.entries.flatMap { (key, names) -> names.map { it to key } }.toMap()
        val raws = palette.map { name -> RAW_NAME.matchEntire(name)!!.groupValues[1].uppercase() to name }
            .filter { (family, _) -> family in families }
            .map { (family, name) -> Triple(family, name.uppercase(), app.resources.getColor(app.resources.getIdentifier(name, "color", app.packageName), null)) }
            .sortedBy { PALETTE_FAMILIES.keys.indexOf(families.getValue(it.first)) }
        raws.forEach { (family, name, color) ->
            val themed = theme.raw[name] ?: theme.palettes[families.getValue(family)]?.let { paletteAt(it, toneOf(color)) } ?: return@forEach
            byRgb.putIfAbsent(color and RGB, themed and RGB)
        }
    }

    // The themed view color, keeping [argb]'s alpha, or null when the theme leaves it.
    fun themed(argb: Long): Long? {
        val color = argb.toInt()
        val rgb = byRgb[color and RGB] ?: return null
        return ((color and RGB.inv()) or rgb).toLong() and 0xFFFFFFFFL
    }
}

private fun parseColor(text: String): Int {
    val hex = text.removePrefix("#")
    val rgb = hex.substring(0, 6).toInt(16)
    val alpha = if (hex.length == 8) hex.substring(6).toInt(16) else 0xFF
    return (alpha shl 24) or rgb
}

private fun channel(argb: Int, shift: Int) = ((argb shr shift) and 0xFF) / 255.0

private fun linear(c: Double) = if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

private fun gamma(c: Double) = if (c <= 0.0031308) c * 12.92 else 1.055 * c.pow(1 / 2.4) - 0.055

// CIELAB lightness, the tone palettes are indexed by.
private fun toneOf(argb: Int): Double {
    val y = 0.2126 * linear(channel(argb, 16)) + 0.7152 * linear(channel(argb, 8)) + 0.0722 * linear(channel(argb, 0))
    return if (y > 216.0 / 24389) 116 * cbrt(y) - 16 else y * 24389 / 27
}

private fun toOklab(argb: Int): DoubleArray {
    val (r, g, b) = listOf(16, 8, 0).map { linear(channel(argb, it)) }
    val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
    val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
    val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
    return doubleArrayOf(
        0.2104542553 * l + 0.793617785 * m - 0.0040720468 * s,
        1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s,
        0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s,
    )
}

private fun fromOklab(lab: DoubleArray): Int {
    val l = (lab[0] + 0.3963377774 * lab[1] + 0.2158037573 * lab[2]).pow(3)
    val m = (lab[0] - 0.1055613458 * lab[1] - 0.0638541728 * lab[2]).pow(3)
    val s = (lab[0] - 0.0894841775 * lab[1] - 1.291485548 * lab[2]).pow(3)
    val rgb = listOf(
        4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
        -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
        -0.0041960863 * l - 0.7034186147 * m + 1.707614701 * s,
    ).map { (gamma(it.coerceIn(0.0, 1.0)) * 255).toInt().coerceIn(0, 255) }
    return opaque((rgb[0] shl 16) or (rgb[1] shl 8) or rgb[2]).toInt()
}

// The palette's color at [tone], mixed in Oklab between the stops around it.
private fun paletteAt(palette: List<Pair<Double, Int>>, tone: Double): Int {
    val upper = palette.indexOfFirst { it.first >= tone }
    if (upper == 0) return palette.first().second
    if (upper == -1) return palette.last().second
    val (lowTone, low) = palette[upper - 1]
    val (highTone, high) = palette[upper]
    val amount = (tone - lowTone) / (highTone - lowTone)
    val (a, b) = toOklab(low) to toOklab(high)
    return fromOklab(DoubleArray(3) { a[it] + (b[it] - a[it]) * amount })
}
