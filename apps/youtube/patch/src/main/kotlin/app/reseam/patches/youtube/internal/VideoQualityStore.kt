// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.enumConstant
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.points

// The menu passes how the pick compares to the playing stream, and this when nothing plays yet.
private const val NOTHING_PLAYING = -2
private const val PICKED_IN_MENU = "VIDEO_QUALITY_SETTING_ADVANCED_MENU"

/** Keeps the quality picked by hand, with the playback it was picked for. */
internal val qualityStore = classTarget("quality store") {
    bytecode.findClass(method("quality store failure") { strings("Failed to update manual video quality selection.") }.owner)
        ?: error("The quality store class is missing")
}

/** Runs before every choice of a stream, whichever client the streams come from. */
internal val streamChoice = method("stream choice") {
    calls(storeQuality)
    paramCount(4)
    param(0, Type.Boolean)
    param(2, Type.String)
}

private val storeQuality = method("store quality") {
    inClass(qualityStore)
    paramCount(5)
    param(0, Type.Int)
    param(1, Type.Int)
    param(2, Type.Long)
    param(3, Type.String)
    returns(Type.Void)
}

private val qualitySource = klass("quality source") { enumConstants(PICKED_IN_MENU) }

private val storeSource = method("store quality source") {
    inClass(qualityStore)
    params(Type.String, qualitySource.descriptor)
    returns(Type.Void)
}

private val storedQuality = method("stored quality") {
    inClass(qualityStore)
    params(Type.Int)
    custom { returnType.startsWith("L") }
}

private val noFormats = fieldTarget("no formats") {
    method("stored quality constructor") {
        inClass(klass(storedQuality.returnType))
        name("<init>")
    }.points("empty sets") { opcode(Opcode.SGET_OBJECT) }.all.last().field().ref
}

/** Stores [resolution] in [store] as if it was picked in the menu for [playback]. Without the source YouTube stays on Auto. */
internal fun CodeScope.storePickedQuality(store: ValueRef, resolution: ValueRef, playback: ValueRef) {
    val now = callStatic("java.lang.System", "currentTimeMillis", "()J")
    val picked = store.cast(qualityStore.descriptor)
    picked.call(storeSource, playback, staticField(qualitySource.enumConstant(PICKED_IN_MENU)))
    picked.call(storeQuality, resolution, int(NOTHING_PLAYING), now, playback, staticField(noFormats))
}
