// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubespoof

import app.reseam.patch.CodeScope
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.settings.ChoiceSetting
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.valueOf
import app.reseam.patch.settings.whenEnabled
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.patches.youtubecommon.videoIdGetter
import app.reseam.youtube.spoof.bindings.OfflineStreams

private const val CHECK_CACHE_BYTES = 102400L

fun PatchRuntime.answerRefusedDownloads(setting: ToggleSetting) {
    fun CodeScope.answer(response: ValueRef, target: ValueRef) = whenEnabled(setting) {
        whenNotNull(response.field(offlineStateField)) {
            whenNull(response.field(streamInputField)) {
                val replaced = OfflineStreams.replaceOfflineStreams(protobufBytes(response))
                whenNotNull(replaced) {
                    target.assign(parsePlayerResponse(replaced))
                }
            }
        }
    }
    playerResponseReceiver.before {
        whenInstanceOf(param(0), playerResponseClass.descriptor) { answer(param(0).cast(playerResponseClass.descriptor), param(0)) }
    }
    playerResponseModel.methods("player response model constructors") {
        name("<init>")
        param(0, playerResponseClass.descriptor)
    }.forEach { before { answer(param(0), param(0)) } }
}

/**
 * Answers downloads the server allows as well, for an app whose own offline streams a download cannot
 * fetch. Only fresh responses: stored ones are rebuilt for the whole library at startup.
 */
fun PatchRuntime.answerAllowedDownloads(setting: ToggleSetting) {
    playerResponseReceiver.before {
        whenEnabled(setting) {
            whenInstanceOf(param(0), playerResponseClass.descriptor) {
                val response = param(0).cast(playerResponseClass.descriptor)
                whenNotNull(response.field(offlineStateField)) {
                    whenNotNull(response.field(streamInputField)) {
                        val replaced = OfflineStreams.replaceOfflineStreams(protobufBytes(response))
                        whenNotNull(replaced) { param(0).assign(parsePlayerResponse(replaced)) }
                    }
                }
            }
        }
    }
}

/**
 * Leaves only the formats of [setting]'s container to download, in each fresh offline response. A patch that answers
 * offline responses must be applied first, so this sees its answer.
 */
fun PatchRuntime.chooseDownloadFormat(setting: ChoiceSetting) {
    playerResponseReceiver.before {
        whenInstanceOf(param(0), playerResponseClass.descriptor) {
            val response = param(0).cast(playerResponseClass.descriptor)
            whenNotNull(response.field(offlineStateField)) {
                whenNotNull(response.field(streamInputField)) {
                    val chosen = OfflineStreams.withDownloadFormat(protobufBytes(response), valueOf(setting))
                    whenNotNull(chosen) { param(0).assign(parsePlayerResponse(chosen)) }
                }
            }
        }
    }
}

/** Requests direct streams in pieces. The cache opens the next request by itself until it has all of a stream. */
fun PatchRuntime.requestStreamsInPieces(setting: ToggleSetting) {
    openNextSource.point("cache request store") {
        opcode(Opcode.IPUT_OBJECT)
        field { type(cacheRequest.type) }
    }.captureAs("request", cacheRequest.type).before {
        whenEnabled(setting) {
            val request = capture("request")
            val length = OfflineStreams.requestLength(request.fieldOfType("android.net.Uri"), request.field(requestLength))
            request.assign(request.call(requestSubrange, long(0), length))
        }
    }
}

/** Runs [code] after the app wraps each player response in its model, with the video ID and the response. */
fun PatchRuntime.afterPlayerResponse(code: CodeScope.(videoId: ValueRef, response: ValueRef) -> Unit) {
    playerResponseModel.methods("player response models") {
        name("<init>")
        param(0, playerResponseClass.descriptor)
    }.forEach { after { code(thisObject.call(responseVideoId), param(0)) } }
}

/** Runs [code] after the app wraps each player response in its model, with the response's details of the video. */
fun PatchRuntime.afterVideoDetails(code: CodeScope.(details: ValueRef) -> Unit) = afterPlayerResponse { _, response ->
    val details = response.field(videoDetailsField)
    whenNotNull(details) { code(details) }
}

/** Keeps downloads playable when the server refuses their offline state as it renews it. */
fun PatchRuntime.answerRefusedOfflineStates(setting: ToggleSetting) {
    val stateClass = classTarget("offline state") {
        bytecode.findClass(offlineStateField.type) ?: error("The offline state class is missing")
    }
    offlinePolicyUpdates.forEach {
        before {
            whenEnabled(setting) {
                val state = paramOfType(stateClass.descriptor)
                val allowed = OfflineStreams.allowRefusedState(protobufBytes(state))
                whenNotNull(allowed) { state.assign(parseProtobuf(stateClass, "offline state", allowed)) }
            }
        }
    }
}

// Reads a stream from the cache or, where it has none, opens a request and caches what comes back.
private val openNextSource = method("cache open next source") {
    strings("exo_redir")
    literals(CHECK_CACHE_BYTES)
    params(Type.Boolean)
    returns(Type.Void)
}

private val cacheRequest = openNextSource.point("cache request") { opcode(Opcode.IGET_OBJECT) }.field("cache request field")

private val requestSubrange = method("request subrange") {
    inClass(classTarget("request") { bytecode.findClass(cacheRequest.type) ?: error("The request class is missing") })
    params(Type.Long, Type.Long)
    returns(cacheRequest.type)
}

private val requestLength = requestSubrange.point("request length") { opcode(Opcode.IGET_WIDE) }.field("request length field")

private val offlinePolicyUpdates = methods("offline video policy updates") { strings("updateVideoPolicy") }

private val playerResponseReceiver = method("player response receiver") {
    calls(createStreamingData)
    params(Type.Object)
    returns(Type.Void)
}

private val offlineAction = klass("offline state action") { strings("REFRESH_AD", "DELETE_AD") }
private val offlineActionForNumber = method("offline state action lookup") {
    inClass(offlineAction)
    flags(AccessFlags.STATIC)
    params(Type.Int)
}

private val offlineActionCheck = method("offline state action check") {
    flags(AccessFlags.STATIC)
    returns(Type.Boolean)
    params(videoIdGetter.owner)
    calls(offlineActionForNumber)
}

private val offlineStateGetter = offlineActionCheck.point("offline state getter call") {
    invokeInterface { params() }
}.callee("offline state getter")
private val responseOfflineState = method("player response offline state") {
    inClass(playerResponseModel)
    name(offlineStateGetter.name)
    params()
}

internal val offlineStateField = responseOfflineState.point("offline state read") {
    opcode(Opcode.IGET_OBJECT)
    field { owner(playerResponseClass.descriptor) }
}.field("player response offline state field")
