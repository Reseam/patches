// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.crowdcache

import app.reseam.bundle.Logger
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.json.JSONObject

/**
 * Lookups in one namespace, gathered for a moment so items shown together cost one request. The entries found,
 * none after a failed request, arrive on a background thread.
 */
class CrowdcacheLookups(private val namespace: String) {
    private class Lookup(val keys: List<String>, val onResult: (Map<String, JSONObject>) -> Unit)

    private val pending = mutableListOf<Lookup>()
    private val thread = Executors.newSingleThreadScheduledExecutor()

    fun lookup(keys: List<String>, onResult: (Map<String, JSONObject>) -> Unit) {
        val first = synchronized(pending) { pending.isEmpty().also { pending += Lookup(keys, onResult) } }
        if (first) thread.schedule(::send, GATHER_MS, TimeUnit.MILLISECONDS)
    }

    private fun send() {
        val batch = synchronized(pending) { pending.toList().also { pending.clear() } }
        val found = batch.flatMap { it.keys }.distinct().chunked(Crowdcache.MAX_LOOKUP).map(::find).reduce(Map<String, JSONObject>::plus)
        batch.forEach { it.onResult(found.filterKeys(it.keys::contains)) }
    }

    private fun find(keys: List<String>): Map<String, JSONObject> =
        runCatching { Crowdcache.lookup(namespace, keys) }
            .onFailure { Logger.warn(it) { "Crowdcache $namespace lookup failed" } }
            .getOrDefault(emptyMap())

    private companion object {
        const val GATHER_MS = 150L
    }
}
