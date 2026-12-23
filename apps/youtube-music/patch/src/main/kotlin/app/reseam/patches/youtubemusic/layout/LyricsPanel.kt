// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.layout

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.youtubemusic.lyrics.bindings.Lyrics

/** Lets the lyrics extension change the lyrics panel, in the order it needs. */
internal val lyricsPanel = patch {
    compatibleWith(YOUTUBE_MUSIC)

    execute {
        panelRequestValues.all.forEach { it.before { param(0).assign(Lyrics.panelRequestValue(thisObject, param(0))) } }
        sendPanelRequest.before { whenTrue(Lyrics.changesPanels()) { Lyrics.beforePanelRequest(thisObject) } }
        panelModelInit.before {
            whenTrue(Lyrics.changesPanels()) {
                val changed = Lyrics.changed(protobufBytes(param(0)))
                whenNotNull(changed) { param(0).assign(parseProtobuf(panelResponse, "panel response", changed)) }
            }
        }
    }
}

private val panelRequest = method("panel request") { strings("get_panel"); params() }

private val emptyPanel = method("panel service constructor") {
    inClass(classTarget("panel service") { bytecode.findClass(panelRequest.owner) ?: error("The panel service class is missing") })
    name("<init>")
}.point("empty panel response") { opcode(Opcode.SGET_OBJECT) }.field("empty panel response")

private val panelResponse = classTarget("panel response") {
    bytecode.findClass(emptyPanel.owner) ?: error("The panel response class is missing")
}

private val panelModelInit = method("panel model constructor") {
    name("<init>")
    params(panelResponse.descriptor)
}

private val panelRequestClass = classTarget("panel request class") {
    bytecode.findClass(panelRequest.returnType) ?: error("The panel request class is missing")
}

private val panelRequestValues = panelRequestClass.methods("panel request values") {
    params(Type.String)
    returns(Type.Void)
}

private val sendPanelRequest = method("send panel request") {
    inClass(panelRequestClass)
    flags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    params()
    returns(Type.Void)
}
