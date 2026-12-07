// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods

// Older screens format counts with these helpers, which spell a million "1.0M" or "1M".
internal val compactCountFormatters =
    listOf("1.0M", "1M").map { million ->
        methods("compactCounts") { strings(million, "K", "M", "B") }
    }

// Newer screens, the feed buttons included, format through TikTok's number formatter instead.
internal val numberNotation =
    klass("numberNotation") { enumConstants("STANDARD", "SCIENTIFIC", "COMPACT", "DYNAMIC") }

// The constructor every other one delegates to takes Kotlin's default-argument mask as an Int.
internal val numberFormatOptions =
    klass("numberFormatOptions") { hasInstanceField(numberNotation.descriptor) }
        .method("<init>") { hasParam(Type.Int) }
