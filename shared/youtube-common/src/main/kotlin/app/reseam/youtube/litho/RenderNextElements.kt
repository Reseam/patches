// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("RenderNextElements")

package app.reseam.youtube.litho

import app.reseam.bundle.Logger
import app.reseam.bundle.postToMainThread
import app.reseam.runtime.Export
import app.reseam.youtube.core.debug
import java.util.Collections
import java.util.WeakHashMap

// A container without children, which the app itself draws for an element it cannot show.
private val emptyContainer = byteArrayOf(0x0A, 0x06, 0xBA.toByte(), 0xA2.toByte(), 0xE1.toByte(), 0xDD.toByte(), 0x04, 0x00)

/** What a processor was last asked to draw. [entry] is the method asked, among those the patch hooks. */
private class Request(val entry: Int, val element: Any, val width: Int, val height: Int, val state: Any?)

private val requests = Collections.synchronizedMap(WeakHashMap<Any, Request>())
private val preparing = ThreadLocal<Any?>()

// A parsed element equals another with the same content, and a render waits for one element.
private class Identity(private val element: Any) {
    override fun equals(other: Any?) = other is Identity && other.element === element

    override fun hashCode() = System.identityHashCode(element)
}

@Export
fun requested(processor: Any, entry: Int, element: Any?, width: Int, height: Int, state: Any?) {
    if (element != null) requests[processor] = Request(entry, element, width, height, state)
}

/** Asks [processor] to draw [element] with the method numbered [entry]. */
@Export external fun request(processor: Any, entry: Int, element: Any, width: Int, height: Int, state: Any?)

@Export external fun parse(element: ByteArray): Any

/**
 * The element RenderNext draws in place of [element]: with the tree rewrites applied, or empty when a filter hides
 * it. RenderNext resolves templates and lays out in native code and shows no component before layout, so a filter
 * sees the root alone.
 */
@Export fun prepare(element: ByteArray?): ByteArray? = element?.let { whilePreparing(it) { prepared(it) } }

/** [prepare] for an element the app holds parsed, as the items of a list inside an element. */
@Export
fun prepareParsed(element: Any?): Any? {
    val bytes = encodeElement(element) ?: return element
    val prepared = whilePreparing(element!!) { prepared(bytes) }
    return if (prepared === bytes) element else parse(prepared)
}

private fun prepared(element: ByteArray): ByteArray {
    val rewritten = withTreeRewrites(element)
    val identifier = identifierOf(rewritten) ?: return rewritten
    Logger.debug { "RenderNext draws $identifier" }
    return if (isRootFiltered(identifier, rewritten)) emptyContainer else rewritten
}

private inline fun <T> whilePreparing(element: Any, block: () -> T): T {
    val outer = preparing.get()
    preparing.set(element)
    try {
        return block()
    } finally {
        preparing.set(outer)
    }
}

/** The element this thread prepares for RenderNext, which its processors draw again when asked to. */
internal fun renderNextRender(): Render? {
    val element = preparing.get() ?: return null
    return Render(Identity(element), {}) { drawAgain(element) }
}

private fun drawAgain(element: Any) {
    val drawing = synchronized(requests) { requests.filterValues { it.element === element }.toList() }
    if (drawing.isEmpty()) return
    postToMainThread {
        drawing.forEach { (processor, asked) ->
            // The app skips a request for the array it drew last, and the same bytes now prepare differently.
            if (requests[processor] === asked)
                request(processor, asked.entry, (element as? ByteArray)?.copyOf() ?: element, asked.width, asked.height, asked.state)
        }
    }
}
