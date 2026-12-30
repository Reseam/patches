// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.point

// Extensions of the watch-next response.
private const val PLAYER_OVERLAY = 78882851L
private const val WATCH_NEXT_RESULTS = 51779735L

/** Makes the model of what YouTube shows with a video: its queue, related videos and player overlay. */
internal val watchNextConstructor = method("watch next model constructor") {
    flags(AccessFlags.CONSTRUCTOR)
    paramCount(1)
    literals(PLAYER_OVERLAY, WATCH_NEXT_RESULTS)
}

internal val watchNextVideoId = watchNextConstructor
    .point("watch next video ID") { opcode(Opcode.IPUT_OBJECT); field { type(Type.String) } }
    .field()

internal val watchNextPlayerOverlay = watchNextConstructor
    .point("player overlay extension") { literal(PLAYER_OVERLAY) }
    .next { opcode(Opcode.IPUT_OBJECT) }
    .field()
