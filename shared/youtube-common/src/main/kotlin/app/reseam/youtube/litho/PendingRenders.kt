// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.litho

import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap

private class Waiting(val count: Int, val arrived: Boolean)

private val waiting = ConcurrentHashMap<Any, Waiting>()

/**
 * The value, when it is ready. Otherwise null, and once it is, what this thread renders is rendered again when
 * nothing else it waits for is left. A null value changes nothing, so it renders nothing.
 */
fun <T> CompletableFuture<T>.valueOrRenderLater(): T? {
    if (isDone) return getNow(null)
    val render = renderNextRender() ?: lithoRender() ?: return null
    waiting.merge(render.target, Waiting(1, false)) { waits, _ -> Waiting(waits.count + 1, waits.arrived) }
    whenComplete { value, _ ->
        if (value != null) render.arrived()
        var again = false
        waiting.computeIfPresent(render.target) { _, waits ->
            val arrived = waits.arrived || value != null
            if (waits.count > 1) Waiting(waits.count - 1, arrived) else null.also { again = arrived }
        }
        if (again) render.again()
    }
    return null
}
