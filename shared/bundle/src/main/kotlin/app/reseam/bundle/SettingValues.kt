// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.bundle

import android.graphics.Color
import app.reseam.runtime.TextValue
import java.util.Locale

/** The setting as a color, as [parseColor] reads it; an unparsable value falls back to the declared default. */
val TextValue.color: Int
    get() = parseColor(value) ?: Color.parseColor(default)

/** A color as people type it: hex digits with or without `#` or `0x`, or a color name. Null when it is neither. */
fun parseColor(text: String): Int? {
    val name = text.trim()
    val hex = name.removePrefix("#").removePrefix("0x").removePrefix("0X")
    return runCatching { Color.parseColor("#$hex") }.recoverCatching { Color.parseColor(name) }.getOrNull()
}

/** A multiline setting as one entry per line, lowercased for matching. */
val TextValue.lines: List<String>
    get() = value.lines().map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }
