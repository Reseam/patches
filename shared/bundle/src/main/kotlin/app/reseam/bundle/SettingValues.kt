// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.bundle

import android.graphics.Color
import app.reseam.runtime.TextValue
import java.util.Locale

/** The setting as a color; an unparsable value falls back to the declared default. */
val TextValue.color: Int
    get() = runCatching { Color.parseColor(value) }.getOrElse { Color.parseColor(default) }

/** A multiline setting as one entry per line, lowercased for matching. */
val TextValue.lines: List<String>
    get() = value.lines().map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }
