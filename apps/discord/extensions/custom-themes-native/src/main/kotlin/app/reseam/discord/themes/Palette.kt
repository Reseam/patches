// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.themes

import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

internal const val RGB = 0xFFFFFF
private val SEED_TONES = listOf(0, 4, 6, 10, 12, 17, 20, 22, 24, 30, 40, 50, 60, 70, 80, 87, 90, 92, 94, 95, 96, 98, 99, 100)
private const val GAMUT_TOLERANCE = 1e-4

/** Colors by tone from 0 (black) to 100 (white), sorted by tone. */
class Palette(val stops: List<Stop>) {
    class Stop(val tone: Double, val color: Int)

    /** The color at [tone], mixed in Oklab between the stops around it. */
    fun at(tone: Double): Int {
        val upper = stops.indexOfFirst { it.tone >= tone }
        if (upper == 0) return stops.first().color
        if (upper == -1) return stops.last().color
        val (low, high) = stops[upper - 1] to stops[upper]
        val amount = (tone - low.tone) / (high.tone - low.tone)
        val (a, b) = toOklab(low.color) to toOklab(high.color)
        return toArgb(toLinear(DoubleArray(3) { a[it] + (b[it] - a[it]) * amount }))
    }

    companion object {
        /** [seed]'s hue at every tone, as close to its chroma as the sRGB gamut allows. */
        fun fromSeed(seed: Int): Palette {
            val (_, a, b) = toOklab(seed)
            val hue = atan2(b, a)
            val chroma = hypot(a, b)
            return Palette(SEED_TONES.map { tone ->
                val lightness = search(24) { lightnessOf(toLinear(inGamut(it, hue, chroma))) < tone }
                Stop(tone.toDouble(), toArgb(toLinear(inGamut(lightness.middle, hue, chroma))))
            })
        }
    }
}

/** CIELAB lightness, the tone palettes are indexed by. */
internal fun toneOf(argb: Int) = lightnessOf(linear(argb))

private class Bounds(val low: Double, val high: Double) {
    val middle get() = (low + high) / 2
}

// Halves the range from 0 to [high], moving up while [isBelow] holds.
private fun search(steps: Int, high: Double = 1.0, isBelow: (Double) -> Boolean): Bounds =
    (0 until steps).fold(Bounds(0.0, high)) { range, _ -> if (isBelow(range.middle)) Bounds(range.middle, range.high) else Bounds(range.low, range.middle) }

private fun inGamut(lightness: Double, hue: Double, chroma: Double): DoubleArray {
    fun at(chroma: Double) = doubleArrayOf(lightness, chroma * cos(hue), chroma * sin(hue))
    fun fits(chroma: Double) = toLinear(at(chroma)).all { it >= -GAMUT_TOLERANCE && it <= 1 + GAMUT_TOLERANCE }
    return at(if (fits(chroma)) chroma else search(16, chroma, ::fits).low)
}

private fun lightnessOf(linear: DoubleArray): Double {
    val (r, g, b) = linear.map { it.coerceIn(0.0, 1.0) }
    val y = 0.2126 * r + 0.7152 * g + 0.0722 * b
    return if (y > 216.0 / 24389) 116 * cbrt(y) - 16 else y * 24389 / 27
}

private fun linear(argb: Int) = DoubleArray(3) { index ->
    val channel = ((argb shr (16 - 8 * index)) and 0xFF) / 255.0
    if (channel <= 0.04045) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
}

private fun toArgb(linear: DoubleArray): Int = linear.fold(0xFF) { argb, value ->
    val channel = value.coerceIn(0.0, 1.0)
    val encoded = if (channel <= 0.0031308) channel * 12.92 else 1.055 * channel.pow(1 / 2.4) - 0.055
    (argb shl 8) or (encoded * 255).roundToInt()
}

private fun toOklab(argb: Int): DoubleArray {
    val (r, g, b) = linear(argb)
    val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
    val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
    val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
    return doubleArrayOf(
        0.2104542553 * l + 0.793617785 * m - 0.0040720468 * s,
        1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s,
        0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s,
    )
}

private fun toLinear(oklab: DoubleArray): DoubleArray {
    val (lightness, a, b) = oklab
    val l = cube(lightness + 0.3963377774 * a + 0.2158037573 * b)
    val m = cube(lightness - 0.1055613458 * a - 0.0638541728 * b)
    val s = cube(lightness - 0.0894841775 * a - 1.291485548 * b)
    return doubleArrayOf(
        4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
        -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
        -0.0041960863 * l - 0.7034186147 * m + 1.707614701 * s,
    )
}

private fun cube(value: Double) = value * value * value
