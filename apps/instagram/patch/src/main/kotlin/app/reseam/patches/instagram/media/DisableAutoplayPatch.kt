// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.media

import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.instagram.settings.PlaybackSettings
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

val disableAutoplay = patch(InstagramPatchStrings.disableAutoplay) {
    description(InstagramPatchStrings.disableAutoplayDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Playback, PlaybackSettings.disableVideoAutoplay))

    execute {
        gate(PlaybackSettings.disableVideoAutoplay) {
            autoplayAllowed.alwaysReturn(false)
        }
    }
}

private val autoplayAllowed = method("autoplayAllowed") {
    strings("VideoAutoplayChecker", "Video autoplay not allowed, reason: %s")
    returns(Type.Boolean)
}
