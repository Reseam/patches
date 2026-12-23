// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtubemusic.queue

import app.reseam.youtube.core.Menus
import app.reseam.youtube.core.Proto

/** The song, playlist or album a ⋮ menu is about, which its Play next and Add to queue name. */
class MenuTarget private constructor(target: ByteArray) {
    val videoId = Proto.string(target, 1)
    val playlistId = Proto.string(target, 2)

    companion object {
        const val ENDPOINT = 163162354

        fun of(menu: ByteArray): MenuTarget? =
            Proto.fields(menu)
                .filter { it.number == Menus.ITEMS }
                .mapNotNull { it.bytes }
                .flatMap { Proto.fields(it) }
                .filter { it.wireType == Proto.WIRE_LENGTH }
                .firstNotNullOfOrNull { renderer ->
                    Proto.bytes(checkNotNull(renderer.bytes), Menus.ITEM_COMMAND)
                        ?.let { Proto.bytes(it, ENDPOINT) }
                        ?.let { Proto.bytes(it, 1) }
                }
                ?.let(::MenuTarget)
    }
}
