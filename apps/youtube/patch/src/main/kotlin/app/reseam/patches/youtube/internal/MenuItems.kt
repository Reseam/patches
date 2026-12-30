// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.CodeScope
import app.reseam.patch.ExtClass
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.reserveLocal
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.youtube.navigation.bindings.CardMenus

private const val LIST_POPUP_WINDOW = "android.widget.ListPopupWindow"

/** Registers [source], an extension class extending `MenuRows`. Call from `execute` of a patch that depends on [cardMenusHook]. */
fun PatchRuntime.registerMenuRows(source: ExtClass) {
    appEntry { CardMenus.register(newInstance(source.descriptor)) }
}

val cardMenusHook = patch {
    compatibleWith(YOUTUBE)

    execute {
        menuCommandResolver.before {
            val withRows = CardMenus.commandWithRows(protobufBytes(param(0)), paramOfType("java.util.Map"))
            whenNotNull(withRows) { param(0).assign(parseProtobuf(commandClass, "command", withRows)) }
        }
        nativeMenuOpenings.all.also { check(it.isNotEmpty()) { "No ⋮ opens a native menu" } }.forEach { opening ->
            opening.captureArgumentAs("renderer", 1).captureArgumentAs("button", 2).before {
                val withRows = CardMenus.withRows(protobufBytes(capture("renderer")), capture("button"))
                whenNotNull(withRows) { capture("renderer").assign(parseProtobuf(menuSheetRenderer, "menu renderer", withRows)) }
            }
        }
        afterMenuItemClick { CardMenus.onClick(protobufBytes(it.cast(menuItem.descriptor))) }
    }
}

private val menuRowItem = menuSheetTap.point("menu row") { opcode(Opcode.CHECK_CAST) }
    .next { opcode(Opcode.IGET_OBJECT) }
    .field("menu row item")

internal val menuItem = classTarget("menu item") {
    bytecode.findClass(menuRowItem.type) ?: error("The menu item class is missing")
}

/** Emits [hook], which gets the tapped item, where a menu has closed and run the item's command. */
internal fun PatchRuntime.afterMenuItemClick(hook: CodeScope.(ValueRef) -> Unit) {
    menuSheetTap.after {
        whenInstanceOf(param(0), menuRowItem.owner) { hook(param(0).cast(menuRowItem.owner).field(menuRowItem)) }
    }
    // Popup rows take the command from the item with one helper, whether they keep the item typed or not.
    menuItemClicks.all.also { check(it.isNotEmpty()) { "No popup row routes its item" } }.forEach { click ->
        val item = click.reserveLocal("menuItem", Type.Object)
        click.point { invokeStatic { params(menuItem.descriptor) } }.captureArgumentAs("item", 0).before {
            local(item).assign(capture("item"))
        }
        click.after { whenNotNull(local(item)) { hook(local(item)) } }
    }
}

private val menuPopup = klass("menu popup") {
    strings("anchor_view")
    hasInstanceField(LIST_POPUP_WINDOW)
}

private val showPopup = method("show menu popup") {
    inClass(menuPopup)
    paramCount(4)
    custom { parameterTypes.first() == menuSheetRenderer.descriptor }
}

// Views that are not elements open their menu themselves, on a tap or a long press.
private val nativeMenuOpenings = methods("native menu taps") {
    inClass(menuPopup)
    params(Type.View)
    calls(showPopup)
}.points("native menu opening") { calls(showPopup) }

private val popupDismiss = method("menu popup dismiss") {
    inClass(menuPopup)
    params()
    returns(Type.Void)
    calls { owner(LIST_POPUP_WINDOW); name("dismiss") }
}

// The popup rows' tap handlers, the callers of the popup's dismiss that also route a command.
private val menuItemClicks = methods("menu item clicks") {
    calls(popupDismiss)
    calls(routeEndpoint)
    paramCount(1)
    returns(Type.Void)
}
