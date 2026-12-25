// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("LithoRenders")

package app.reseam.youtube.litho

import app.reseam.bundle.postToMainThread
import app.reseam.runtime.Export
import java.lang.ref.WeakReference
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicReference

private val layingOut = ThreadLocal<Any?>()
private val rendering = ThreadLocal<AtomicReference<Any?>?>()
// Data a render waits for, so it renders once when the last arrives, and only if any arrived.
private class Waiting(val count: Int, val arrived: Boolean)

private val waiting = ConcurrentHashMap<Any, Waiting>()
@Volatile private var layoutPool: Executor? = null

/**
 * What a thread renders. [arrived] drops what the render keeps of the data it did without, and [again] renders once
 * more. Renders that share a [target] render together.
 */
internal class Render(val target: Any, val arrived: () -> Unit, val again: () -> Unit)

@Export
fun layoutPoolCreated(pool: Executor) {
    layoutPool = pool
}

@Export fun enterLayout(tree: Any): Any? = layingOut.get().also { layingOut.set(tree) }

@Export
fun exitLayout(outer: Any?) {
    layingOut.set(outer)
}

@Export fun enterElement(cache: AtomicReference<Any?>): Any? = rendering.get().also { rendering.set(cache) }

@Suppress("UNCHECKED_CAST")
@Export
fun exitElement(outer: Any?) {
    rendering.set(outer as AtomicReference<Any?>?)
}

/** Gives [tree]'s root a new identity, which makes litho lay it out again. */
@Export external fun renderAgain(tree: Any)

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

// An element keeps its component, so the one this thread renders drops it before its tree is laid out again.
private fun lithoRender(): Render? {
    val tree = layingOut.get() ?: return null
    val element = WeakReference(rendering.get() ?: return null)
    return Render(tree, { element.get()?.set(null) }) { schedule(tree) }
}

// Litho's own layout thread, so the main thread only mounts the result.
private fun schedule(tree: Any) {
    val render = Runnable { renderAgain(tree) }
    layoutPool?.execute(render) ?: postToMainThread(render::run)
}
