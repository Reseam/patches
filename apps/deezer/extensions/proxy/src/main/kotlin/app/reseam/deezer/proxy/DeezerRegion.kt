// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.deezer.proxy

import android.os.SystemClock
import app.reseam.bundle.Logger

private const val RECHECK_MS = 30 * 60_000L
private const val RETRY_MS = 60_000L

/** Whether Deezer serves the user's own connection, asked again every half hour so a new network or VPN is picked up. */
internal object DeezerRegion {
    /** The last answer, read without waiting for a check. */
    @Volatile
    var closed = false
        private set
    private var checkAfter = 0L

    @Synchronized
    fun isClosed(): Boolean {
        if (SystemClock.elapsedRealtime() < checkAfter) return closed
        runCatching { !requestJson("https://api.deezer.com/infos").getBoolean("open") }
            .onSuccess {
                closed = it
                checkAfter = SystemClock.elapsedRealtime() + RECHECK_MS
            }
            .onFailure {
                checkAfter = SystemClock.elapsedRealtime() + RETRY_MS
                Logger.error(it) { "Deezer region check failed" }
            }
        return closed
    }
}
