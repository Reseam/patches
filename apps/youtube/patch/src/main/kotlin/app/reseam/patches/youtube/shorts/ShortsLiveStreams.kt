// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.shorts

import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.points
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.youtube.shorts.bindings.ShortsLiveStreams

/** Takes the live streams out of what the Shorts player will show next, so there is no page for them. */
internal fun hideShortsLiveStreams() {
    ShortsLiveStreams.responseBytes.implement { returnValue(protobufBytes(param(0).cast(sequenceResponse.descriptor))) }
    ShortsLiveStreams.parseResponse.implement { returnValue(parseProtobuf(sequenceResponse, "Shorts sequence response", param(0))) }

    methods("Shorts sequence readers") {
        accesses { owner(sequenceResponse.descriptor); type(repeatedField.descriptor) }
        custom { owner != sequenceResponse.descriptor }
    }.points("Shorts sequence read") {
        opcode(Opcode.IGET_OBJECT)
        field { owner(sequenceResponse.descriptor); type(repeatedField.descriptor) }
    }.all.also { check(it.isNotEmpty()) { "Nothing reads the Shorts sequence" } }.forEach {
        it.captureArgumentAs("response", 0, sequenceResponse.descriptor).before {
            capture("response").assign(ShortsLiveStreams.withoutLiveStreams(capture("response")).cast(sequenceResponse.descriptor))
        }
    }
}

private val sequenceRequest = method("Shorts sequence request") {
    name("<init>")
    strings("reel/reel_watch_sequence")
}

private val sequenceLoader = method("Shorts sequence request factory") { returns(sequenceRequest.owner) }

/** Lists the Shorts to show next. Its loader, or the service the loader is given, names it before the response for one Short. */
private val sequenceResponse = classTarget("Shorts sequence response") {
    val loader = bytecode.findClass(sequenceLoader.owner) ?: error("The Shorts sequence loader is missing")
    val service = bytecode.findClass(loader.methods.first { it.name == "<init>" }.parameterTypes.first())
    listOfNotNull(loader, service)
        .flatMap { it.methods }
        .filter { it.name == "<init>" }
        .flatMap { it.instructions }
        .mapNotNull { it.fieldRef }
        .filter { it.definingClass == it.fieldType }
        .mapNotNull { bytecode.findClass(it.fieldType) }
        .first { message -> message.instanceFields.any { LIST in bytecode.findClass(it.fieldType)?.info?.interfaces.orEmpty() } }
}

private val repeatedField = classTarget("Shorts sequence list") {
    sequenceResponse.classDef.instanceFields
        .mapNotNull { bytecode.findClass(it.fieldType) }
        .distinctBy { it.descriptor }
        .single { LIST in it.info.interfaces }
}

private const val LIST = "Ljava/util/List;"
