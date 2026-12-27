// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("LivePlayers")

package app.reseam.twitch.embeddedads

import app.reseam.bundle.postToMainThread
import app.reseam.runtime.Export
import com.amazonaws.ivs.player.Player
import java.util.WeakHashMap

private val playing = WeakHashMap<Player, Unit>()

@Export
fun onPlay(player: Any?) {
    if (player is Player) synchronized(playing) { playing[player] = Unit }
}

@Export
fun onStop(player: Any?) {
    synchronized(playing) { playing.remove(player) }
}

/** Moves the player of the stream with the variant at [variantUrl] to the live edge, where a paused player goes when it resumes. */
internal fun rejoinLive(variantUrl: String) {
    postToMainThread {
        val players = synchronized(playing) { playing.keys.toList() }
        // A player's path is the master playlist it plays, which lists its variants.
        players.filter { it.path?.contains(variantUrl) == true }.forEach {
            it.pause()
            it.play()
        }
    }
}
