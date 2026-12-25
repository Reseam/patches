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

/**
 * Hands the extension every element RenderNext is about to draw. RenderNext is the app's second renderer: it
 * resolves templates and lays the element out in native code, so no litho hook sees it. The server picks the
 * renderer for each element, and litho cannot draw every element meant for RenderNext.
 */
internal fun PatchRuntime.installRenderNextHooks() {
    if (bytecode.findClass(PROCESSOR) == null) return
    val natives = elementNatives.flatMap { native -> processor.methods("RenderNext $native") { name(native) }.all }
    val (ofBytes, ofPointers) = natives.partition { it.parameterTypes[1] == BYTES }

    // The app hands the bytes over on a thread of its own, so preparing them there keeps it off the main thread.
    ofBytes.forEach { native ->
        methods("callers of ${native.name}") { calls(native) }.points { calls(native) }.forEach {
            captureArgumentAs("element", 1).before { capture("element").assign(RenderNextElements.prepare(capture("element"))) }
        }
    }

    val ofParsed = ofPointers
        .flatMap { native -> processor.methods("RenderNext parsed elements") { calls(native) }.all }
        .distinctBy { it.descriptor }
    val parsed = ofParsed.map { it.parameterTypes.first() }.distinct().single()
    ofParsed.forEach { it.before { param(0).assign(RenderNextElements.prepareParsed(param(0)).cast(parsed)) } }
    RenderNextElements.parse.implement {
        val element = newInstance(parsed)
        element.call(protobufBufferSetter, param(0))
        returnValue(element)
    }

    // Every way the app asks a processor to draw an element, so the extension can ask the same again.
    val requests = processor.methods("RenderNext requests") { returns(Type.Void); flags(AccessFlags.PUBLIC) }.all.filter { request ->
        val (element, others) = request.parameterTypes.let { it.firstOrNull() to it.drop(1) }
        (element == BYTES || element == parsed) && others.all { it == Type.Int || it == RETAINED_STATE } &&
            (others.isNotEmpty() || ofParsed.any { it.descriptor == request.descriptor })
    }
    requests.forEachIndexed { number, request ->
        val sizes = request.positionsOf(Type.Int)
        val state = request.positionsOf(RETAINED_STATE).firstOrNull()
        request.before {
            RenderNextElements.requested(
                thisObject, int(number), param(0),
                sizes.getOrNull(0)?.let(::param) ?: int(0), sizes.getOrNull(1)?.let(::param) ?: int(0), state?.let(::param) ?: nullObject,
            )
        }
    }
    RenderNextElements.request.implement {
        requests.forEachIndexed { number, request ->
            whenEqual(param(1), int(number)) {
                val sizes = request.positionsOf(Type.Int)
                val arguments = request.parameterTypes.mapIndexed { position, type ->
                    when (position) {
                        0 -> param(2).cast(type)
                        in sizes -> param(3 + sizes.indexOf(position))
                        else -> param(5).cast(type)
                    }
                }
                param(0).cast(PROCESSOR).call(request, *arguments.toTypedArray())
                returnVoid()
            }
        }
        returnVoid()
    }
}

private fun MethodTarget.positionsOf(type: String) = parameterTypes.indices.filter { parameterTypes[it] == type }
