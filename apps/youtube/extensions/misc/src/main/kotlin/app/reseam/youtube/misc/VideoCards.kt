// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("VideoCards")

package app.reseam.youtube.misc

import app.reseam.runtime.Export
import app.reseam.youtube.navigation.BrowsePage
import app.reseam.youtube.settings.AppearanceSettings

private const val NEW_CARDS = "21.51.370"
private const val OLD_CARDS = "21.30.216"

/** The version to ask for a page as: YouTube picks the cards by it. */
@Export
fun feedAppVersion(version: String, page: String?): String =
    when (AppearanceSettings.videoCards.value) {
        "NEW" -> if (page == BrowsePage.LIBRARY) version else maxOf(version, NEW_CARDS)
        "OLD" -> minOf(version, OLD_CARDS)
        else -> version
    }
