// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("LithoRenders")

package app.reseam.youtube.litho

import app.reseam.bundle.postToMainThread
import app.reseam.runtime.Export
import java.lang.ref.WeakReference
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicReference

private val layingOut = ThreadLocal<Any?>()
private val rendering = ThreadLocal<AtomicReference<Any?>?>()
@Volatile private var layoutPool: Executor? = null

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

// An element keeps its component, so the one this thread renders drops it before its tree is laid out again.
internal fun lithoRender(): Render? {
    val tree = layingOut.get() ?: return null
    val element = WeakReference(rendering.get() ?: return null)
    return Render(tree, { element.get()?.set(null) }) { schedule(tree) }
}

// Litho's own layout thread, so the main thread only mounts the result.
private fun schedule(tree: Any) {
    val render = Runnable { renderAgain(tree) }
    layoutPool?.execute(render) ?: postToMainThread(render::run)
}
