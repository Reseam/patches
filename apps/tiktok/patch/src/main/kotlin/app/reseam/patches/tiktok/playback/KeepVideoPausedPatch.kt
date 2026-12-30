// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.playback.bindings.KeepPaused
import app.reseam.tiktok.settings.PlaybackSettings
import app.reseam.tiktok.settings.TikTokStrings

// The code TikTok's player returns when it declines to resume.
private const val RESUME_DECLINED = "101"

val keepVideoPaused =
    patch(TikTokPatchStrings.keepVideoPaused) {
        description(TikTokPatchStrings.keepVideoPausedDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Playback,
                TikTokStrings.sectionPlayback,
                PlaybackSettings.keepVideoPaused,
            ),
        )

        execute {
            gate(PlaybackSettings.keepVideoPaused) {
                videoTap.point { string("video_pause") }.before { KeepPaused.videoPaused() }
                videoTap.point { string("video_play") }.before { KeepPaused.videoStarted() }
                resumeCalls.all
                    .also { check(it.isNotEmpty()) { "No resume calls on the video player" } }
                    .forEach {
                        it.before {
                            whenTrue(KeepPaused.isPaused()) { returnValue(string(RESUME_DECLINED)) }
                        }
                    }
                keepPlayingResume.before { whenTrue(KeepPaused.isPaused()) { returnVoid() } }
                listOf(hidePlayIcon, fadePlayIcon).forEach {
                    it.before { whenTrue(KeepPaused.isPaused()) { returnVoid() } }
                }
                playCalls.all
                    .also { check(it.isNotEmpty()) { "No play calls on the video player" } }
                    .forEach { it.before { KeepPaused.videoStarted() } }
            }
        }
    }

private val videoTap =
    method("videoTap") {
        inClass(klass("com.ss.android.ugc.aweme.feed.controller.PlayerController"))
        strings("video_pause", "video_play")
    }

private val videoPlayer =
    klass("videoPlayer") {
        strings("PlayerManager", "tryResumePlay", "tryPrerenderVideoAcrossPage")
    }

private val resumeCalls = videoPlayer.methods("resumeCalls") { strings("tryResumePlay") }

private val keepPlayingResume =
    method("keepPlayingResume") {
        inClass(videoPlayer)
        strings("resumePlay")
    }

private val hidePlayIcon =
    klass("com.ss.android.ugc.aweme.feed.panel.BaseListFragmentPanel").method("hideIvPlay")

// Sets the icon's opacity. TikTok makes it invisible when the user comes back to the page.
private val fadePlayIcon =
    method("fadePlayIcon") {
        inClass(
            klass("com.ss.android.ugc.feed.platform.panel.playbutton.PlayButtonComponent")
        )
        params(Type.Float)
        returns(Type.Void)
    }

private val playCalls = videoPlayer.methods("playCalls") { strings("tryPlay") }
