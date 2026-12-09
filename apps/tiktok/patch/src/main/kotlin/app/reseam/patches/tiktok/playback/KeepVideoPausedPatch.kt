// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.playback

import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.playback.bindings.KeepPaused
import app.reseam.tiktok.settings.PlaybackSettings
import app.reseam.tiktok.settings.TikTokStrings

// Code TikTok's player returns when it declines to resume.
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
                videoTap.before { KeepPaused.tapStarted() }
                videoTap.after { KeepPaused.tapEnded() }
                log.info("Keep paused: ${videoTap.descriptor} records when the user pauses a video.")

                resumeCalls.all
                    .ifEmpty { error("No resume calls on the video player") }
                    .forEach { resume ->
                        resume.before {
                            whenTrue(KeepPaused.skipResume()) {
                                returnValue(string(RESUME_DECLINED))
                            }
                        }
                        log.info(
                            "Keep paused: ${resume.descriptor} does not resume a video the user paused."
                        )
                    }

                keepPlayingResume.before { whenTrue(KeepPaused.skipResume()) { returnVoid() } }
                log.info(
                    "Keep paused: ${keepPlayingResume.descriptor} does not resume a video the user paused."
                )

                playCalls.all
                    .ifEmpty { error("No play calls on the video player") }
                    .forEach { play ->
                        play.before { KeepPaused.newVideoStarted() }
                        log.info(
                            "Keep paused: ${play.descriptor} forgets the pause when a video starts."
                        )
                    }
            }
        }
    }
