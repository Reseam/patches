// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.playback

import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.PlaybackSettings
import app.reseam.tiktok.settings.TikTokStrings

val keepClearDisplay =
    patch(TikTokPatchStrings.keepClearDisplay) {
        description(TikTokPatchStrings.keepClearDisplayDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Playback,
                TikTokStrings.sectionPlayback,
                PlaybackSettings.keepClearDisplay,
            ),
        )

        execute {
            gate(PlaybackSettings.keepClearDisplay) {
                swipeResetsClearDisplay.alwaysReturn()
                log.info(
                    "Clear display: ${swipeResetsClearDisplay.descriptor} no longer turns it off when you swipe."
                )

                // TikTok only carries Clear display to the videos next to the one it was turned on
                // in, so each video that comes on screen, ads aside, takes its feed's state.
                videoSelected.after {
                    val video = thisObject.call(videoOfCell)
                    whenNotNull(video) { whenTrue(video.call(videoIsAd)) { returnVoid() } }
                    val feed =
                        thisObject.callVirtual(VIDEO_CELL, "getEventType", "()Ljava/lang/String;")
                    val clear = call(clearDisplayStates).call(feedInClearDisplay, feed)
                    thisObject.call(setVideoClearDisplay, clear, bool(false))
                }
                log.info(
                    "Clear display: ${videoSelected.descriptor} applies its feed's state through ${setVideoClearDisplay.descriptor}."
                )
            }
        }
    }
