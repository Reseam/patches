// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.misc

import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.playlistHook
import app.reseam.youtube.settings.PlayerSettings
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.video.bindings.Playlists

private const val SKIP_ON_PLAYABILITY_ERROR = 109608350L
private const val UNPLAYABLE = 2

val skipMembersOnlyVideos = patch(YouTubePatchStrings.skipMembersOnlyVideos) {
    description(YouTubePatchStrings.skipMembersOnlyVideosDescription)
    compatibleWith(YOUTUBE)
    dependsOn(playlistHook)
    settings(youTubeSettings, section(YouTubeSettingsPages.Player, YouTubeStrings.sectionPlayer, PlayerSettings.skipMembersOnlyVideos))

    execute {
        gate(PlayerSettings.skipMembersOnlyVideos) {
            // YouTube skips removed and private videos of a list by itself, up to a limit in a row. For a video that is
            // for members only the server tells it not to.
            skipOnError.after {
                whenEqual(param(0).field(playabilityStatus), int(UNPLAYABLE)) {
                    whenTrue(Playlists.isFromList(param(1))) { capture("skipOnError").assign(bool(true)) }
                }
            }
        }
    }
}

// Made from a video's playability status and its ID.
private val playbackError = method("playback error") {
    flags(AccessFlags.STATIC)
    paramCount(2)
    param(1, Type.String)
    literals(SKIP_ON_PLAYABILITY_ERROR)
}

private val playabilityStatus = playbackError
    .point("playability status") { opcode(Opcode.IGET); field { type(Type.Int) } }
    .field()

private val skipOnError = playbackError
    .point("skip on error") { opcode(Opcode.IGET_BOOLEAN) }
    .captureAs("skipOnError", Type.Boolean)
