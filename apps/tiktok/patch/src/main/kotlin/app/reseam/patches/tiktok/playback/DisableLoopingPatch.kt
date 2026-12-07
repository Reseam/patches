// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.playback

import app.reseam.patch.Type
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.PlaybackSettings
import app.reseam.tiktok.settings.TikTokStrings

private const val EXPECTED_LOOP_CALLS = 3

val disableLooping =
    patch(TikTokPatchStrings.disableLooping) {
        description(TikTokPatchStrings.disableLoopingDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Playback,
                TikTokStrings.sectionPlayback,
                PlaybackSettings.disableLooping,
            ),
        )

        execute {
            val loopCalls = engineLoops.all
            check(loopCalls.size == EXPECTED_LOOP_CALLS) {
                "Expected $EXPECTED_LOOP_CALLS feed loop calls, found ${loopCalls.size}"
            }
            gate(PlaybackSettings.disableLooping) {
                loopCalls.forEach {
                    it.captureArgumentAs("loop", 1, Type.Boolean).before {
                        capture("loop").assign(bool(false))
                    }
                    log.info(
                        "Disable looping: ${it.method.descriptor} stops the feed player's engine from looping."
                    )
                }
            }
        }
    }
