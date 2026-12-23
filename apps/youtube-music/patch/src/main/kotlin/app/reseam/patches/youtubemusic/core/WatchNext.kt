// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.core

import app.reseam.patch.CodeScope
import app.reseam.patch.ExtMethod
import app.reseam.patch.classTarget
import app.reseam.patch.invoke
import app.reseam.patch.method
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.protobufBytes

private val storeWatchNext = method("store watch next response") { strings("Error inserting watch next response") }

internal val watchNextModelInit = classTarget("watch next model") {
    bytecode.findClass(storeWatchNext.parameterTypes.last()) ?: error("The watch next model class is missing")
}.method("<init>") { paramCount(1) }

private val watchNextResponse = classTarget("watch next response") {
    bytecode.findClass(watchNextModelInit.parameterTypes.single()) ?: error("The watch next response class is missing")
}

/** Hands the response a watch next model is made from to [rewrite], which returns null to leave it as it is. */
internal fun CodeScope.rewriteWatchNext(rewrite: ExtMethod) {
    val rewritten = rewrite(protobufBytes(param(0)))
    whenNotNull(rewritten) { param(0).assign(parseProtobuf(watchNextResponse, "watch next response", rewritten)) }
}
