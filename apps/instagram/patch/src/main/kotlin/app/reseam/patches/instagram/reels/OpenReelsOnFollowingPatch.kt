// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.reels

import app.reseam.instagram.settings.PlaybackSettings
import app.reseam.patch.Type
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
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

private const val REELS_SOURCE = "com.instagram.clips.intf.ClipsViewerSource"

val openReelsOnFollowing = patch(InstagramPatchStrings.openReelsOnFollowing) {
    description(InstagramPatchStrings.openReelsOnFollowingDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Playback, PlaybackSettings.openReelsOnFollowing))

    execute {
        gate(PlaybackSettings.openReelsOnFollowing) {
            startLaneSaved.before {
                whenEqual(capture("lane"), staticField(forYou)) { capture("lane").assign(staticField(following)) }
            }
        }
    }
}

private val reelsSources = klass(REELS_SOURCE)

private val forYou = reelsSources.enumConstant("CLIPS_TAB")

private val following = reelsSources.enumConstant("CLIPS_CONNECTED")

// The Reels tab saves its lane once when it is created, on accounts that have the For You and Following lanes.
private val startLaneSaved = method("reelsTabCreated") { strings("ClipsTabFragment.onCreate") }
    .point { string("yellowstone_source") }
    .next { invokeVirtual { params(Type.String, Type.Object) } }
    .captureArgumentAs("lane", 2, REELS_SOURCE)
