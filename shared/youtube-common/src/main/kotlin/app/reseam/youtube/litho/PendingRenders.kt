// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.litho

import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference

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

private const val KEPT_RENDERS = 40

/** Renders the latest cards that called [track] again, for a change that reaches what is on screen. Every part of a card calls it. */
class TrackedRenders {
    private class Card(val again: () -> Unit) {
        val parts: MutableSet<AtomicReference<Any?>> = Collections.newSetFromMap(WeakHashMap())
    }

    private val latest =
        object : LinkedHashMap<Any, Card>(KEPT_RENDERS, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Any, Card>) = size > KEPT_RENDERS
        }

    fun track() {
        val render = renderNextRender() ?: lithoRender() ?: return
        synchronized(latest) {
            val card = latest.getOrPut(render.target) { Card(render.again) }
            render.part?.get()?.let(card.parts::add)
        }
    }

    fun renderAgain() {
        val cards = synchronized(latest) { latest.values.toList().also { latest.clear() } }
        cards.forEach { card ->
            card.parts.forEach { it.set(null) }
            card.again()
        }
    }
}
