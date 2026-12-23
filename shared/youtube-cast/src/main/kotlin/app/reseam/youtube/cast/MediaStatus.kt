// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

import org.json.JSONObject

/** What the app that plays our media tells about it. */
internal class MediaStatus(status: JSONObject) {
    private val player = status.optString("playerState")
    private val idleReason = status.optString("idleReason")

    val session = status.getInt("mediaSessionId")
    val url = status.optJSONObject("media")?.optString("contentId")
    val position = (status.optDouble("currentTime", 0.0) * 1000).toLong()
    val isIdle = player == "IDLE"
    val failed = idleReason == "ERROR"

    val state =
        when {
            player == "PLAYING" -> ReceiverState.PLAYING
            player == "PAUSED" -> ReceiverState.PAUSED
            isIdle && idleReason in setOf("FINISHED", "CANCELLED", "ERROR") -> ReceiverState.IDLE
            else -> ReceiverState.LOADING
        }
}
