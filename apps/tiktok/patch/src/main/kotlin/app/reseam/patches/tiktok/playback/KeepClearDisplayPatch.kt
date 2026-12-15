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
                clearDisplayPanelCreated.after { thisObject.call(keepClearDisplayOnSwipe) }
                log.info(
                    "Clear display: ${clearDisplayPanelCreated.descriptor} calls ${keepClearDisplayOnSwipe.descriptor} to keep it on across swipes."
                )

                // TikTok only carries Clear display to the videos next to the one it was turned on
                // in, so each video that comes on screen takes its feed's state.
                videoSelected.after {
                    val feed =
                        thisObject.callVirtual(VIDEO_CELL, "getEventType", "()Ljava/lang/String;")
                    val clear = call(clearDisplayStates).call(feedInClearDisplay, feed)
                    call(setVideoClearDisplay, thisObject, clear, bool(false))
                }
                log.info(
                    "Clear display: ${videoSelected.descriptor} applies its feed's state through ${setVideoClearDisplay.descriptor}."
                )
            }
        }
    }
