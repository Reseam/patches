// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.ref
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.reserveLocal
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patch.skipWhen
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.labelledField
import app.reseam.patches.x.core.xSettings
import app.reseam.x.settings.TimelineSettings
import app.reseam.x.settings.XStrings
import app.reseam.x.textselection.bindings.LinkSelection

val selectLinkText = patch(XPatchStrings.selectLinkText) {
    description(XPatchStrings.selectLinkTextDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionTimeline, TimelineSettings.selectLinkText))

    execute {
        gate(TimelineSettings.selectLinkText) {
            // A link takes every touch on it for itself, and a selection only starts with a touch nothing has taken.
            val change = selectionTouch.reserveLocal("change", touch.descriptor)
            val startsNow = selectionTouch.point { invokeStatic { params(touch.descriptor); returns(Type.Boolean) } }.captureArgumentAs("change", 0)
            startsNow.before { local(change).assign(capture("change")) }
            startsNow.next { resultOf(Type.Boolean) }.captureAs("starts", Type.Boolean).after {
                whenTrue(local(change).field(isPressed)) {
                    whenFalse(local(change).field(wasPressed)) { capture("starts").assign(bool(true)) }
                }
            }
            selectionStart.before { LinkSelection.started() }
        }
        // Letting go of the link would open it. The link hears of that before the selection does.
        selectionEnds.forEach { before { LinkSelection.ended() } }
        linkOpeners.points("linkOpens") { invokeInterface { owner(linkListener.type) } }.forEach { skipWhen { LinkSelection.isSelecting() } }
    }
}

private val touch = klass("touch") { strings("PointerInputChange(id=") }

private val isPressed = touch.labelledField("pressed")

private val wasPressed = touch.labelledField("previousPressed")

private val selectionTouch = selectionGesture("selectionTouch", parameters = 2)

private val selectionHold = selectionGesture("selectionHold", parameters = 4)

private fun selectionGesture(name: String, parameters: Int) = method(name) {
    calls { params(touch.descriptor); returns(Type.Boolean) }
    flags(AccessFlags.STATIC)
    paramCount(parameters)
    custom { owner.startsWith("Landroidx/compose/foundation/text/selection/") }
}

private val selectionStart = selectionHold.point { invokeInterface { paramCount(2); hasParam(Type.Long) } }

private val selectionEnds = selectionHold.points { invokeInterface { params(); returns(Type.Void) } }

private val linkListener = fieldTarget("linkListener") {
    klass("link") { strings("LinkAnnotation.Clickable(tag=") }.classDef.instanceFields
        .single { bytecode.findClass(it.fieldType)?.isInterface == true }.ref
}

private val linkOpeners = methods("linkOpeners") { calls { owner(linkListener.type) } }
