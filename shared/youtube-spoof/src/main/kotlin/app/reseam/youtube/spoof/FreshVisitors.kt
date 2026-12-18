// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.spoof

import android.os.SystemClock
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.minutes

private val exhaustedMilliseconds = 10.minutes.inWholeMilliseconds
private val recentMilliseconds = 1.minutes.inWholeMilliseconds

internal class IssuedVisitor(val id: String) {
    private val issuedAt = SystemClock.elapsedRealtime()
    val isRecent: Boolean
        get() = SystemClock.elapsedRealtime() - issuedAt < recentMilliseconds
}

internal object FreshVisitors {
    private val byClient = ConcurrentHashMap<ClientType, IssuedVisitor>()
    private val exhaustedUntil = ConcurrentHashMap<ClientType, Long>()

    fun of(client: ClientType): IssuedVisitor? = byClient[client]

    fun exhausted(client: ClientType): Boolean = (exhaustedUntil[client] ?: 0) > SystemClock.elapsedRealtime()

    fun exhaust(client: ClientType) {
        exhaustedUntil[client] = SystemClock.elapsedRealtime() + exhaustedMilliseconds
    }

    fun keep(client: ClientType, visitor: IssuedVisitor) {
        byClient[client] = visitor
    }

    fun forget(client: ClientType) {
        byClient.remove(client)
    }
}
