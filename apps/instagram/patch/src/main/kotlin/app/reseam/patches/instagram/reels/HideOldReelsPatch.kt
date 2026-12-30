// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.reels

import app.reseam.instagram.reels.bindings.RecentReels
import app.reseam.instagram.settings.PlaybackSettings
import app.reseam.patch.before
import app.reseam.patch.fieldOfType
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.REELS_CONFIG
import app.reseam.patches.instagram.core.REELS_SOURCE
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.reelsConfig
import app.reseam.patches.instagram.core.signatureCheck
import app.reseam.patches.instagram.refs.reelRefs
import app.reseam.patches.instagram.refs.reelsShown

val hideOldReels = patch(InstagramPatchStrings.hideOldReels) {
    description(InstagramPatchStrings.hideOldReelsDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck, reelRefs)
    settings(instagramSettings, section(InstagramSettingsPages.Playback, PlaybackSettings.reelsAge))

    execute {
        reelsShown.forEach { shown ->
            shown.before { param(0).assign(RecentReels.recent(param(0), thisObject.fieldOfType(REELS_CONFIG).field(source))) }
        }
    }
}

private val source = reelsConfig.fieldOfType(REELS_SOURCE)
