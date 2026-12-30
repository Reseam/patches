// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.playback

import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.musicActivity
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val castToSpeakers = patch(YouTubeMusicPatchStrings.castToSpeakers) {
    description(YouTubeMusicPatchStrings.castToSpeakersDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Playback, YouTubeMusicStrings.sectionCasting, YouTubeMusicSettings.castToSpeakers))

    execute {
        gate(YouTubeMusicSettings.castToSpeakers) { castToSpeakersAllowed.alwaysReturn(true) }
    }
}

private val showPremiumDialog = method("speaker refused event") {
    name("handleCastAudioRouteUnsupportedEvent")
}.point("speaker refused dialog") { invokeVirtual { params(); returns(Type.Void) } }
    .callee()

private val checkSpeakerAccount = method("speaker account check") {
    inClass(musicActivity)
    paramCount(1)
    returns(Type.Void)
    calls(showPremiumDialog)
}

private val castToSpeakersAllowed = checkSpeakerAccount.point("speaker account check call") {
    invokeVirtual { params(); returns(Type.Boolean) }
}.callee("castToSpeakersAllowed")
