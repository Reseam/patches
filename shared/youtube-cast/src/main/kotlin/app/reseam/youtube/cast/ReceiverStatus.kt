// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

internal enum class ReceiverState { LOADING, PLAYING, PAUSED, IDLE }

/**
 * What the device reports. [media] is the [CastMedia.id] it is about, or null once the device plays someone else's, and
 * [failed] whether the device gave up on it.
 */
internal class ReceiverStatus(val media: String?, val state: ReceiverState, val position: Long, val failed: Boolean)

/** Reports come from the connection's own thread. */
internal interface ReceiverListener {
    fun onStatus(status: ReceiverStatus)

    /** [level] goes from 0 to 1. */
    fun onVolume(level: Float)

    /** The device or the network ended the connection. */
    fun onClosed()
}
