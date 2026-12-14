// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.downloads

import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.videoIdGetter
import app.reseam.patches.youtubecommon.videoStageEventConstructor
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.downloads.bindings.SmartDownloads
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

private const val RUN_COMMAND = "reseam_run_command"

val unlockSmartDownloads = patch(YouTubeMusicPatchStrings.unlockSmartDownloads) {
    description(YouTubeMusicPatchStrings.unlockSmartDownloadsDescription)
    compatibleWith(YOUTUBE_MUSIC)
    dependsOn(unlockDownloads)
    settings(
        youTubeMusicSettings,
        section(
            YouTubeMusicSettingsPages.Playback,
            YouTubeMusicStrings.sectionDownloads,
            YouTubeMusicSettings.smartDownloadsListened,
            YouTubeMusicSettings.smartDownloadsLimit,
        ),
    )

    execute {
        // The extension runs the commands it builds through the app's own runner, from this method.
        klass(resolveCommand.owner).addMethod(RUN_COMMAND, "([B)V") {
            thisObject.call(resolveCommand, parseProtobuf(command, "command", param(0)), SmartDownloads.emptyContext())
            returnVoid()
        }
        log.info("Smart downloads: ${resolveCommand.descriptor} runs the downloads the extension requests.")

        resolveCommand.before { SmartDownloads.onRunner(thisObject) }
        gate(YouTubeMusicSettings.smartDownloadsListened) {
            videoStageEventConstructor.before {
                whenNotNull(param(1)) { SmartDownloads.onSongPlayed(param(1).call(videoIdGetter)) }
            }
        }
        log.info("Smart downloads: ${videoStageEventConstructor.descriptor} requests a download for each song that plays.")
    }
}

