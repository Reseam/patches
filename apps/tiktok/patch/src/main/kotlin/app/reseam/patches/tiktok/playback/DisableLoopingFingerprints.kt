// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.points

private val engineSetLooping = klass("com.ss.ttvideoengine.TTVideoEngine").method("setLooping")

// Another class reads is_play_loop too; only the feed player's options method loops the engine.
private val playOptions =
    method("playOptions") {
        strings("is_play_loop")
        calls(engineSetLooping)
    }

// The feed player loops by default and on every player type's request, always through these engine
// calls. They stay call-site points: the engine method is shared with other features, and the
// options method starts playback before it returns, so a hook after it would set the flag too late.
internal val engineLoops =
    methods("feedPlayerLoops") {
            inClass(klass(playOptions.owner))
            calls(engineSetLooping)
        }
        .points("engineLoop") { calls(engineSetLooping) }
