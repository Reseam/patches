// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.klass
import app.reseam.patch.method

private val engineSetLooping = klass("com.ss.ttvideoengine.TTVideoEngine").method("setLooping")

// Applies a video's play options to the feed player's engine, looping it by default or on the
// options' request. Another class reads is_play_loop too, but does not loop the engine.
internal val playOptions =
    method("playOptions") {
        strings("is_play_loop")
        calls(engineSetLooping)
    }

// The feed player's own loop switch, which the engine applies to the playing video too.
internal val feedPlayerSetLooping = klass(playOptions.owner).method("setLooping")
