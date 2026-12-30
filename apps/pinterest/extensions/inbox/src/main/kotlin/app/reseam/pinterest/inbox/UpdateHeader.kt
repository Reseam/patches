// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("UpdateHeader")

package app.reseam.pinterest.inbox

import app.reseam.pinterest.download.downloadPins
import app.reseam.runtime.Export

/** The pins the update on [screen] has loaded, without ads. Filled in by the patch. */
@Export external fun pins(screen: Any): List<Any>

/** The icons at the end of the header in [state]. Filled in by the patch. */
@Export external fun endIcons(state: Any): List<Any?>

@Export external fun withEndIcons(state: Any, icons: List<Any?>): Any

@Export
fun addDownload(download: Any): (Any?) -> Any? = { state ->
    state?.let { if (download in endIcons(it)) it else withEndIcons(it, listOf(download) + endIcons(it)) }
}

@Export
fun headerClicks(screen: Any, clicked: (Any?, Any?) -> Any?): (Any?, Any?) -> Any? = { side, index ->
    // Download is the first icon. A header with a single icon gives it no index.
    if ((side as Enum<*>).name == "END" && (index == null || index == 0)) {
        downloadPins(pins(screen))
        // The header ignores what its click handler returns.
        null
    } else {
        clicked(side, index)
    }
}
