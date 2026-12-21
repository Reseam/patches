// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("HideEndScreenSuggestedVideo")

package app.reseam.youtube.playerui

import app.reseam.bundle.Logger
import app.reseam.bundle.mainThreadHandler
import app.reseam.runtime.Export
import app.reseam.youtube.core.debug
import app.reseam.youtube.settings.PlayerOverlaySettings

private val main = mainThreadHandler()

@Volatile private var autoplayEnabled = false

@Export
fun setAutoplayStatus(enabled: Boolean) {
    autoplayEnabled = enabled
    Logger.debug { "HideEndScreenSuggestedVideo.autoplay: $enabled" }
}

@Export
fun suggestionSet(overlay: Any, suggestion: Any?) {
    if (suggestion == null || autoplayEnabled || !PlayerOverlaySettings.hideEndScreenSuggestedVideo.value) return
    Logger.debug { "HideEndScreenSuggestedVideo: closing" }
    // The player shows its replay controls only once the overlay closes the way its Close button does, after it shows.
    main.post { close(overlay) }
}

// Tells every listener the overlay was dismissed, as its Close button does.
private fun close(overlay: Any) = listeners(overlay).forEach(::dismiss)

@Export external fun listeners(overlay: Any): Set<Any>

@Export external fun dismiss(listener: Any)
