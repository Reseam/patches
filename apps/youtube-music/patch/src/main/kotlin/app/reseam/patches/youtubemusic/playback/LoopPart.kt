// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.playback

import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.menuItems
import app.reseam.patches.youtubemusic.core.songMenu
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.playback.bindings.LoopPart
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val loopPart = patch(YouTubeMusicPatchStrings.loopPart) {
    description(YouTubeMusicPatchStrings.loopPartDescription)
    compatibleWith(YOUTUBE_MUSIC)
    dependsOn(songMenu)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Playback, YouTubeMusicStrings.sectionQueue, YouTubeMusicSettings.loopPart))

    execute {
        appEntry { LoopPart.initialize() }
        gate(YouTubeMusicSettings.loopPart) {
            menuItems.after { LoopPart.addLoopRow(protobufBytes(param(0)), result) }
        }
    }
}
