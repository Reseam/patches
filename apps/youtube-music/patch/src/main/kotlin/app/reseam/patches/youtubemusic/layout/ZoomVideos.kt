// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.layout

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubecommon.videoViewLayout
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.musicActivity
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.layout.bindings.VideoZoom
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val zoomVideos = patch(YouTubeMusicPatchStrings.zoomVideos) {
    description(YouTubeMusicPatchStrings.zoomVideosDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Player, YouTubeMusicStrings.sectionPlayer, YouTubeMusicSettings.zoomVideos))

    execute {
        gate(YouTubeMusicSettings.zoomVideos) {
            videoViewLayout.after { VideoZoom.onLayout(thisObject) }
            dispatchTouch.before { whenTrue(VideoZoom.onTouch(thisObject, param(0))) { returnTrue() } }
        }
    }
}

private val dispatchTouch = musicActivity.method("dispatchTouchEvent") {
    params("android.view.MotionEvent")
    returns(Type.Boolean)
}
