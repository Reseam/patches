// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.reels

import app.reseam.instagram.settings.PlaybackSettings
import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

val sortReelsByViews = patch(InstagramPatchStrings.sortReelsByViews) {
    description(InstagramPatchStrings.sortReelsByViewsDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Playback, PlaybackSettings.sortReelsByViews))

    execute {
        gate(PlaybackSettings.sortReelsByViews) { sortGate.alwaysReturn(true) }
    }
}

private val sortMenuTap = method("sortMenuTap") { strings("tap_reels_sort_dropdown") }

// The profile's sorting gate, which the menu's tap and impression handlers both read.
private val sortGate = method("sortGate") {
    calledBy(sortMenuTap)
    params(sortMenuTap.owner)
    returns(Type.Boolean)
}
