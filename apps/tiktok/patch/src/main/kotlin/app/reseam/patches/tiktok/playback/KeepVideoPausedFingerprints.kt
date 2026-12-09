// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patches.tiktok.core.AWEME

// The feed's tap-to-pause handler: it pauses a playing video, or resumes a paused one.
internal val videoTap =
    method("videoTap") {
        inClass(klass("com.ss.android.ugc.feed.platform.panel.player.PlayerComponentTemp"))
        strings("pause")
        params(AWEME, Type.Boolean, Type.Boolean, Type.Boolean)
    }

// The shared video player; its operations log their own names.
private val videoPlayer =
    klass("videoPlayer") { strings("PlayerManager", "tryResumePlay", "tryPrerenderVideoAcrossPage") }

internal val resumeCalls =
    videoPlayer.methods("resumeCalls") { strings("tryResumePlay") }

internal val keepPlayingResume =
    method("keepPlayingResume") {
        inClass(videoPlayer)
        strings("resumePlay")
    }

internal val playCalls = videoPlayer.methods("playCalls") { strings("tryPlay") }
