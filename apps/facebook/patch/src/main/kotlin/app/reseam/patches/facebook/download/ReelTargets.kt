// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.download

import app.reseam.facebook.download.bindings.ReelDownloads
import app.reseam.facebook.download.bindings.ReelTap
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.enumConstant
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patches.facebook.core.PLAYER_ORIGIN

private const val VIDEO_PLAYER_PARAMS = "com.facebook.video.engine.api.VideoPlayerParams"
private const val VIDEO_DATA_SOURCE = "com.facebook.video.engine.api.VideoDataSource"
private const val URI = "android.net.Uri"

/** Adds Download to the sheet behind a reel's menu button. */
internal fun PatchRuntime.addReelDownload() {
    reportRow.before {
        val context = param(2).field(klass(reportRow.parameterTypes[2]).fieldOfType(Type.Context))
        ReelDownloads.addRow(param(7), param(8), context, param(0), param(3))
    }

    val tap = bytecode.findClass(rowInit.parameterTypes[0]) ?: error("Facebook's sheet rows have no click type")
    val tapped = tap.virtualMethods.single()
    ReelTap.target.classDef.addInterface(tap.descriptor)
    ReelTap.target.addMethod(tapped.name, tapped.proto) {
        ReelDownloads.download(thisObject)
        returnVoid()
    }

    ReelDownloads.newRow.implement {
        val icon = call(rowIcon, staticField(klass(rowIcon.parameterTypes[0]).enumConstant("DOWNLOAD")))
        returnValue(newInstance(rowInit.owner, rowInit.proto, param(1).cast(tap.descriptor), icon, nullObject, param(0), nullObject, nullObject, nullObject))
    }
    ReelDownloads.addGrouped.implement {
        call(addGrouped, param(0), param(1), int(0))
        returnVoid()
    }
    ReelDownloads.idOf.implement { returnValue(call(idOf, call(videoOf, param(0).cast(videoOf.parameterTypes[0])))) }
    ReelDownloads.sourceOf.implement {
        val id = call(idOf, call(videoOf, param(0).cast(videoOf.parameterTypes[0])))
        val params = call(players).call(playerState, param(1).cast(PLAYER_ORIGIN), id).field(klass(playerState.returnType).fieldOfType(VIDEO_PLAYER_PARAMS))
        whenNull(params) { returnNull() }
        returnValue(params.field(klass(VIDEO_PLAYER_PARAMS).fieldOfType(VIDEO_DATA_SOURCE)))
    }
    ReelDownloads.hdUrlOf.implement { returnValue(param(0).cast(VIDEO_DATA_SOURCE).field(sourceField("videoHdUri", URI))) }
    ReelDownloads.urlOf.implement { returnValue(param(0).cast(VIDEO_DATA_SOURCE).field(sourceField("videoUri", URI))) }
    ReelDownloads.manifestOf.implement { returnValue(param(0).cast(VIDEO_DATA_SOURCE).field(sourceField("abrManifestContent", Type.String))) }
}

// Adds Report, which every layout of the sheet has: to its rows, or to the grouped ones.
private val reportRow = method("reportRow") {
    inClass(klass("reelMenu") { strings("csr_story_source", "preference_signals_log_data") })
    hasParam(PLAYER_ORIGIN)
    paramCount(13)
}

private val addGrouped = reportRow.point { invokeStatic { params(Type.Object, Type.List, Type.Int) } }.callee("addGrouped")

// A row of the sheet that looks up the reel's player first.
private val captionsRow = method("captionsRow") { strings("fds_control_type_captions_and_translations") }

private val playerStateRead = captionsRow.point { invokeVirtual { params(PLAYER_ORIGIN, Type.String) } }

private val playerState = playerStateRead.callee("playerState")

private val idRead = playerStateRead.previous { invokeStatic { params(Type.Object); returns(Type.String) } }

private val idOf = idRead.callee("idOf")

private val videoOf = idRead.previous { invokeStatic { paramCount(1) } }.callee("videoOf")

private val rowMade = captionsRow.point { invokeDirect { name("<init>"); paramCount(7) } }

private val rowInit = rowMade.callee("rowInit")

private val rowIcon = captionsRow.point { invokeStatic { returns(rowInit.parameterTypes[1]) } }.callee("rowIcon")

private val players = method("players") {
    flags(AccessFlags.STATIC)
    params()
    returns(playerState.owner)
}

private val sourceDump = method("sourceDump") { inClass(klass(VIDEO_DATA_SOURCE)); strings("videoUri", "videoHdUri", "abrManifestContent") }

// The dump reads each field right before it names it.
private fun sourceField(name: String, type: String) = sourceDump.point { string(name) }.previous { field { type(type) } }.field(name)
