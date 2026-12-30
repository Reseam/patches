// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.PlaybackSettings
import app.reseam.tiktok.settings.TikTokStrings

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
            gate(PlaybackSettings.disableLooping) {
                setLooping.before { param(0).assign(bool(false)) }
                playOptions.after { thisObject.call(setLooping, bool(false)) }
            }
        }
    }

// Loops the feed player by default, straight on its engine.
private val playOptions =
    method("playOptions") {
        strings("is_play_loop")
        calls {
            owner("com.ss.ttvideoengine.TTVideoEngine")
            name("setLooping")
        }
    }

private val setLooping =
    method("setLooping") {
        inClass(klass(playOptions.owner))
        name("setLooping")
    }
