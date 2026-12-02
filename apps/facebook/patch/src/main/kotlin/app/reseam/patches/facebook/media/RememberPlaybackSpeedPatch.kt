// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.media

import app.reseam.facebook.media.bindings.PlaybackSpeed
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.PlaybackSettings
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val rememberPlaybackSpeed = patch(FacebookPatchStrings.rememberPlaybackSpeed) {
    description(FacebookPatchStrings.rememberPlaybackSpeedDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Video, FacebookStrings.sectionPlayback, PlaybackSettings.rememberSpeed))

    execute {
        appEntry { PlaybackSpeed.init(application) }
        speedMenuPick.before { PlaybackSpeed.picking() }
        speedSetter.before { param(0).assign(PlaybackSpeed.speed(param(0))) }
        videoBound.after { whenTrue(PlaybackSpeed.reapplies()) { thisObject.call(speedSetter, PlaybackSpeed.remembered()) } }
    }
}

private val speedMenuPick = method("speedMenuPick") { strings("onPlaybackSpeedSelected: no FbGrootPlayer resolved; speed not applied. vid=%s origin=%s") }
