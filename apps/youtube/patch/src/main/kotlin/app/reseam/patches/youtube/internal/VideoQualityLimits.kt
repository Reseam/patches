// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.Type
import app.reseam.patch.addMethod
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.youtube.quality.bindings.Stream

/** Keeps the streams within the limits of a pick. Without one it keeps every lower one, and YouTube picks by the connection. */
internal val streamsWithinLimits = method("streams within limits") {
    inClass(qualityLimits)
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns(Type.List)
    param(0, Type.List)
}

// Built with the highest and the lowest resolution, the reason and the itags.
private val qualityLimits = classTarget("quality limits") {
    val limits = streamChoice.point("new quality limits") {
        invokeDirect { name("<init>"); paramCount(4); hasParam(Type.Int) }
    }.callee("quality limits constructor")
    bytecode.findClass(limits.owner) ?: error("The quality limits class is missing")
}

private val comparedWithHighest = method("compare with limits") {
    inClass(qualityLimits)
    params(Type.Int)
    returns(Type.Int)
}.point("highest resolution") { field { type(Type.Int) } }

internal val highestResolution = comparedWithHighest.field("highest resolution")

internal val lowestResolution = comparedWithHighest.next { field { type(Type.Int) } }.field("lowest resolution")

internal fun implementStreamResolution() {
    val resolution = streamsWithinLimits.point("stream resolution") { invokeVirtual { returns(Type.Int) } }.callee("stream resolution")
    val stream = klass(resolution.owner)
    stream.classDef.addInterface(Stream.descriptor)
    stream.addMethod("patch_getResolution", "()I") {
        returnValue(if (resolution.parameterTypes.isEmpty()) thisObject.call(resolution) else thisObject.call(resolution, bool(false)))
    }
}
