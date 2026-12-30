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
private val observing = ThreadLocal<Any?>()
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

/** An observer builds the card of a home feed whenever its data changes, before any layout. */
@Export fun enterObserver(observer: Any): Any? = observing.get().also { observing.set(observer) }

@Export
fun exitObserver(outer: Any?) {
    observing.set(outer)
}

/** Has [observer] build its card from the data it has. */
@Export external fun observeAgain(observer: Any)

/** Gives [tree]'s root a new identity, which makes litho lay it out again. */
@Export external fun renderAgain(tree: Any)

internal fun lithoRender(): Render? = layoutRender() ?: observing.get()?.let { observer -> Render(observer) { schedule { observeAgain(observer) } } }

// An element keeps its component, so the one this thread renders drops it before its tree is laid out again.
private fun layoutRender(): Render? {
    val tree = layingOut.get() ?: return null
    val part = WeakReference(rendering.get() ?: return null)
    return Render(tree, part) { schedule { renderAgain(tree) } }
}

// Litho's own layout thread, so the main thread only mounts the result.
private fun schedule(render: Runnable) {
    layoutPool?.execute(render) ?: postToMainThread(render::run)
}
