// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.media

import app.reseam.instagram.settings.PlaybackSettings
import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

val muteCarouselMusic = patch(InstagramPatchStrings.muteCarouselMusic) {
    description(InstagramPatchStrings.muteCarouselMusicDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Playback, PlaybackSettings.muteCarouselMusic))

    execute {
        gate(PlaybackSettings.muteCarouselMusic) {
            soundIsOn.after { capture("soundIsOn").assign(bool(false)) }
        }
    }
}

private val playMusic = method("playMusic") { strings("musicDataSource was null for media") }

// Without sound, autoplay draws the sound icon instead of playing; tapping the icon plays without this check.
private val soundIsOn = method("autoplayMusic") { calls(playMusic); hasParam(Type.Float) }
    .point { invokeVirtual { returns(Type.Boolean); params(Type.Boolean) }; then { resultOf() } }
    .captureAs("soundIsOn")
