// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.inbox

import app.reseam.messenger.chat.bindings.ChatMenu
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.reserveLocal
import app.reseam.patch.skipWhen
import app.reseam.patches.messenger.core.IMMUTABLE_LIST
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.THREAD_SUMMARY
import app.reseam.patches.messenger.core.icon
import app.reseam.patches.messenger.core.iconEnum
import app.reseam.patches.messenger.core.threadSummaryModel

private const val MENU_SPEC = "messaging.threadlist.threadmenuitem.ThreadMenuItemInterfaceSpec"

// Rows our patches add to the menu of chats (long press a chat), in Messenger's own row model.
val chatMenu = patch {
    compatibleWith(MESSENGER)

    execute {
        val buildRows = menuRowBuilders.all.first().name
        val tapRow = menuRowTaps.all.first().name
        val builder = menuRowInit.parameterTypes[0]

        val menuRows = method("menuRows") {
            calls { name(buildRows); returns(Type.ArrayList); params() }
            returns(IMMUTABLE_LIST)
            paramCount(1)
        }
        // The call's result reuses the menu's register, so the menu waits in a local.
        val menu = menuRows.reserveLocal("menu", Type.Object)
        val rowsCall = menuRows.point { invokeInterface { name(buildRows); params() } }
        rowsCall.captureArgumentAs("menu", 0).before { local(menu).assign(capture("menu")) }
        rowsCall.next { resultOf() }.captureAs("rows").after { ChatMenu.addRows(capture("rows"), local(menu)) }
        methods("menuTaps") { calls { name(tapRow); params(Type.Int); returns(Type.Void) }; custom { instructionCount > 0 } }
            .points { invokeInterface { name(tapRow); params(Type.Int) } }
            .forEach { captureArgumentAs("menu", 0).captureArgumentAs("id", 1).skipWhen { ChatMenu.tapped(capture("menu"), capture("id")) } }

        ChatMenu.newRow.implement {
            val row = call(method("newMenuRow") { inClass(klass(builder)); returns(builder); params() })
            row.set(pinRowId, param(0))
            row.call(method("menuRowIcon") { inClass(klass(builder)); params(iconEnum.descriptor); returns(Type.Void) }, icon(param(1)))
            row.call(method("menuRowTitle") { inClass(klass(builder)); params(Type.CharSequence); returns(Type.Void) }, param(2))
            row.call(method("menuRowDescription") { inClass(klass(builder)); params(Type.String); returns(Type.Void) }, param(2))
            returnValue(call(method("buildMenuRow") { inClass(klass(builder)); params(builder, Type.String); returns(menuRowInit.owner) }, row, param(3)))
        }
        // Every composite holds exactly one ThreadSummary and one Context.
        val composites = menuRowBuilders.all.map { klass(it.owner) }
        ChatMenu.summaryOf.implement {
            composites.forEach { menu -> whenInstanceOf(param(0), menu.descriptor) { returnValue(param(0).cast(menu.descriptor).field(menu.fieldOfType(THREAD_SUMMARY))) } }
            returnNull()
        }
        ChatMenu.contextOf.implement {
            composites.forEach { menu -> whenInstanceOf(param(0), menu.descriptor) { returnValue(param(0).cast(menu.descriptor).field(menu.fieldOfType(Type.Context))) } }
            returnNull()
        }
        ChatMenu.threadKey.implement { returnValue(threadSummaryModel.member("key", param(0))) }
        ChatMenu.threadName.implement { returnValue(threadSummaryModel.member("name", param(0))) }
    }
}

// Each of the four menu composites builds its rows and handles a tap by the row's id.
private val menuRowBuilders = methods("menuRowBuilders") { strings(MENU_SPEC); returns(Type.ArrayList); params() }
private val menuRowTaps = methods("menuRowTaps") { strings(MENU_SPEC, "onMenuItemSelected"); params(Type.Int) }

private val menuRowInit = method("menuRowInit") {
    inClass(klass("menuRow") { strings("analyticsName", "description") })
    name("<init>")
}

// Pin's row sets its id before anything else.
private val pinRowId = method("pinRow") {
    inClass(klass("com.facebook.messaging.threadlist.threaditemmenu.plugins.core.pinmenuitem.PinMenuItemImplementation"))
    returns(menuRowInit.owner)
}.point { opcode(Opcode.IPUT) }.field("menuRowId")
