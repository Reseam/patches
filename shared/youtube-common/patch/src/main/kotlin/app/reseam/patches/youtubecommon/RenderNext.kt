// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.methods
import app.reseam.patch.points
import app.reseam.youtube.litho.bindings.RenderNextElements

private const val PROCESSOR = "Lcom/google/android/libraries/multiplatform/elements/runtime/NodeTreeProcessorImpl;"
private const val RETAINED_STATE = "Lcom/google/android/libraries/multiplatform/elements/ElementsRetainedState;"
private const val BYTES = "[B"

private val processor = klass(PROCESSOR)

// The native code takes the element to draw through these, as bytes or as a pointer to a parsed message.
private val elementNatives = listOf("jniSetElement", "jniSetElementAndDimensions", "jniGenerateAndPrepare")

/** Hands the extension every element that RenderNext, the app's second renderer, is about to draw. No litho hook sees those. */
internal fun PatchRuntime.installRenderNextHooks() {
    if (bytecode.findClass(PROCESSOR) == null) return
    val (ofBytes, ofPointers) = elementNatives
        .flatMap { native -> processor.methods("RenderNext $native") { name(native) }.all }
        .partition { it.parameterTypes[1] == BYTES }
    val ofParsed = ofPointers
        .flatMap { native -> processor.methods("RenderNext parsed elements") { calls(native) }.all }
        .distinctBy { it.descriptor }

    prepareElements(ofBytes)
    prepareParsedElements(ofParsed)
    repeatRequests(ofParsed)
}

// The app calls these natives on a background thread, which keeps the preparing off the main thread.
private fun prepareElements(natives: List<MethodTarget>) = natives.forEach { native ->
    methods("callers of ${native.name}") { calls(native) }.points { calls(native) }.forEach {
        captureArgumentAs("element", 1).before { capture("element").assign(RenderNextElements.prepare(capture("element"))) }
    }
}

private fun prepareParsedElements(ofParsed: List<MethodTarget>) {
    val parsed = ofParsed.elementType
    ofParsed.forEach { it.before { param(0).assign(RenderNextElements.prepareParsed(param(0)).cast(parsed)) } }
    RenderNextElements.parse.implement {
        val element = newInstance(parsed)
        element.call(protobufBufferSetter, param(0))
        returnValue(element)
    }
}

/** Tells the extension each request to draw an element, and lets it make the same request again. */
private fun repeatRequests(ofParsed: List<MethodTarget>) {
    val requests = processor.methods("RenderNext requests") { returns(Type.Void); flags(AccessFlags.PUBLIC) }.all
        .filter { it.drawsElement(ofParsed) }
        .map(::DrawRequest)
    requests.forEachIndexed { number, request ->
        request.method.before {
            RenderNextElements.requested(
                thisObject, int(number), param(0),
                request.width?.let(::param) ?: int(0), request.height?.let(::param) ?: int(0), request.state?.let(::param) ?: nullObject,
            )
        }
    }
    RenderNextElements.request.implement {
        requests.forEachIndexed { number, request ->
            whenEqual(param(1), int(number)) {
                val arguments = request.method.parameterTypes.mapIndexed { position, type ->
                    when (position) {
                        0 -> param(2).cast(type)
                        request.width -> param(3)
                        request.height -> param(4)
                        else -> param(5).cast(type)
                    }
                }
                param(0).cast(PROCESSOR).call(request.method, *arguments.toTypedArray())
                returnVoid()
            }
        }
        returnVoid()
    }
}

/** A processor's [method] to draw its first parameter, and where it takes the rest; null for what it does not take. */
private class DrawRequest(val method: MethodTarget) {
    private val sizes = method.positionsOf(Type.Int)
    val width = sizes.getOrNull(0)
    val height = sizes.getOrNull(1)
    val state = method.positionsOf(RETAINED_STATE).firstOrNull()
}

private val List<MethodTarget>.elementType
    get() = map { it.parameterTypes.first() }.distinct().single()

// A method that takes an element alone may do anything with it, unless it is known to hand it to the native code.
private fun MethodTarget.drawsElement(ofParsed: List<MethodTarget>): Boolean {
    if (parameterTypes.firstOrNull() !in setOf(BYTES, ofParsed.elementType)) return false
    val others = parameterTypes.drop(1)
    if (others.isEmpty()) return ofParsed.any { it.descriptor == descriptor }
    return others.all { it == Type.Int || it == RETAINED_STATE }
}

private fun MethodTarget.positionsOf(type: String) = parameterTypes.indices.filter { parameterTypes[it] == type }
