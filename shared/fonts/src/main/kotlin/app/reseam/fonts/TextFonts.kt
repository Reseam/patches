// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.fonts

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.text.TextRunShaper
import android.os.Build
import kotlin.math.abs

/** Whether the app draws its text with [typeface], rather than icons or styled content. */
internal fun isText(typeface: Typeface): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) shapesText(typeface) else drawsText(typeface)

private fun shapesText(typeface: Typeface): Boolean {
    val paint = paint(typeface)
    val glyphs = TextRunShaper.shapeTextRun("a", 0, 1, 0, 1, 0f, 0f, false, paint)
    if (glyphs.glyphCount() != 1) return false
    val font = glyphs.getFont(0)
    if (font.file?.let(::isContentFont) == true) return false
    // A font without Latin letters, such as an icon font, draws "a" from a fallback font with other metrics.
    return ownFont(paint, font) && FontData(font.buffer, font.ttcIndex).isText
}

private fun ownFont(paint: Paint, font: Font): Boolean =
    sameMetrics(paint.fontMetrics, Paint.FontMetrics().also { font.getMetrics(paint, it) })

// Android 11 and older do not tell which font draws a glyph. A glyph the typeface lacks comes out as the system font's.
private fun drawsText(typeface: Typeface): Boolean {
    if (fileOf(typeface)?.let(::isContentFont) == true) return false
    val paint = paint(typeface)
    if (paint.measureText("i") == paint.measureText("m")) return false
    val system = fallbacks(typeface).map(::paint)
    val letters = system.minOf { differing(LETTERS, paint, it) }
    if (letters > 0) return letters >= MIN_LETTERS && system.minOf { differing(ACCENTED, paint, it) } >= MIN_ACCENTED
    return system.any { sameMetrics(paint.fontMetrics, it.fontMetrics) && differing(DIGITS, paint, it) == 0 }
}

private fun fallbacks(typeface: Typeface): List<Typeface> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        listOf(Typeface.create(Typeface.DEFAULT, typeface.weight, typeface.isItalic))
    } else {
        SYSTEM_FAMILIES.map { Typeface.create(it, typeface.style) }
    }

private fun differing(characters: String, paint: Paint, other: Paint): Int {
    val widths = FloatArray(characters.length).also { paint.getTextWidths(characters, it) }
    val otherWidths = FloatArray(characters.length).also { other.getTextWidths(characters, it) }
    val bounds = Rect()
    val otherBounds = Rect()
    return characters.indices.count {
        if (widths[it] != otherWidths[it]) return@count true
        paint.getTextBounds(characters, it, it + 1, bounds)
        other.getTextBounds(characters, it, it + 1, otherBounds)
        bounds != otherBounds
    }
}

private fun paint(typeface: Typeface) = Paint().apply {
    this.typeface = typeface
    textSize = PROBE_SIZE
}

private fun sameMetrics(a: Paint.FontMetrics, b: Paint.FontMetrics) =
    abs(a.ascent - b.ascent) < METRIC_TOLERANCE && abs(a.descent - b.descent) < METRIC_TOLERANCE

private const val PROBE_SIZE = 1000f
private const val METRIC_TOLERANCE = 0.1f
private val LETTERS = (('a'..'z') + ('A'..'Z')).joinToString("")
private val ACCENTED = ('À'..'ÿ').filter(Char::isLetter).joinToString("")
private const val DIGITS = "0123456789"

// A few glyphs of a text font can match the system font's.
private const val MIN_LETTERS = 45
private const val MIN_ACCENTED = 32
private val SYSTEM_FAMILIES = listOf("sans-serif", "sans-serif-thin", "sans-serif-light", "sans-serif-medium", "sans-serif-black")
