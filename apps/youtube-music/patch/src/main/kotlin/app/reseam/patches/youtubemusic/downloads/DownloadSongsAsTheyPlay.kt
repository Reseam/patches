// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.downloads

import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.videoIdGetter
import app.reseam.patches.youtubecommon.videoStageEventConstructor
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.patches.youtubesavetodevice.afterDownloadStatus
import app.reseam.youtubemusic.downloads.bindings.PlayedSongs
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val downloadSongsAsTheyPlay = patch(YouTubeMusicPatchStrings.downloadSongsAsTheyPlay) {
    description(YouTubeMusicPatchStrings.downloadSongsAsTheyPlayDescription)
    compatibleWith(YOUTUBE_MUSIC)
    dependsOn(unlockDownloads)
    settings(
        youTubeMusicSettings,
        section(
            YouTubeMusicSettingsPages.Playback,
            YouTubeMusicStrings.sectionDownloads,
            YouTubeMusicSettings.downloadSongsAsTheyPlay,
            YouTubeMusicSettings.playedSongsLimit,
        ),
    )

    execute {
        PlayedSongs.enqueue.implement {
            param(0).cast(downloadQueue.descriptor).call(enqueue, parseProtobuf(downloadAction, "download action", param(1)))
            returnVoid()
        }
        // The app makes the queue once, at launch, so it is kept even while the setting is off.
        downloadQueueConstructor.after { PlayedSongs.setDownloadQueue(thisObject) }
        afterDownloadStatus { videoId, status -> PlayedSongs.onDownloadStatus(videoId, status) }
        gate(YouTubeMusicSettings.downloadSongsAsTheyPlay) {
            videoStageEventConstructor.before {
                whenNotNull(param(1)) { PlayedSongs.onStage(param(0), param(1).call(videoIdGetter)) }
            }
        }
    }
}

private val enqueue = removeTrack.point("enqueue download action") {
    invokeVirtual { paramCount(1); returns(removeTrack.returnType) }
}.callee()

private val downloadQueue = classTarget("download queue") {
    bytecode.findClass(enqueue.owner) ?: error("The download queue class is missing")
}

private val downloadQueueConstructor = method("download queue constructor") {
    inClass(downloadQueue)
    name("<init>")
}

private val downloadAction = classTarget("download action") {
    bytecode.findClass(enqueue.parameterTypes.single()) ?: error("The download action class is missing")
}
