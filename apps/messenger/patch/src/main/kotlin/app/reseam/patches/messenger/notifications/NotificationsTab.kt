// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.notifications

import app.reseam.messenger.notifications.bindings.NotificationsTab
import app.reseam.meta.bindings.ClearNotifications
import app.reseam.patch.ExtMethod
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.redirectTo
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.gate
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.USER_SESSION
import app.reseam.patches.messenger.core.addToolbarButton

private const val PROVIDER = "com.facebook.messaging.inbox.jewel.data.JewelDataProvider"
private const val SERVER_SOURCE = "com.facebook.messaging.inbox.jewel.data.datasource.JewelServerNotificationDataSource"
private const val LISTENABLE_FUTURE = "com.google.common.util.concurrent.ListenableFuture"

// The Notifications tab: its toolbar, its list, and Messenger's own calls to mark and remove a row.
val notificationsTab = patch {
    compatibleWith(MESSENGER)

    execute {
        providerCreated.after { NotificationsTab.created(param(0), thisObject) }
        tabTap.before {
            whenTrue(NotificationsTab.tapped(param(0), param(1), thisObject.field(klass(tabToolbar.owner).fieldOfType(USER_SESSION)))) { returnVoid() }
        }
        // One request takes a list of ids, though Messenger always fills in one.
        readRequest.before { whenTrue(NotificationsTab.gathers(param(2))) { returnVoid() } }
        readRequest.point { invokeStatic { owner("java.util.Collections"); name("singletonList") } }.redirectTo(NotificationsTab.idsToMark)
        removeRequest.point { invokeStatic { paramCount(3); hasParam(LISTENABLE_FUTURE) } }
            .captureArgumentAs("answer", 2)
            .before { ClearNotifications.removalSent(capture("answer")) }

        NotificationsTab.rows.implement {
            returnValue(call(repositoryOf, param(0).cast(PROVIDER)).field(rowsFlow).callInterface(rowsFlow.type, readFlow.name, readFlow.proto).cast(Type.List))
        }
        NotificationsTab.replaceRows.implement {
            returnValue(call(repositoryOf, param(0).cast(PROVIDER)).field(rowsFlow).callInterface(rowsFlow.type, swapFlow.name, swapFlow.proto, param(1), param(2)))
        }
        NotificationsTab.idOf.implement { returnValue(param(0).cast(rowId.owner).field(rowId)) }
        NotificationsTab.sourceOf.implement { returnValue(param(0).cast(rowId.owner).field(klass(rowId.owner).fieldOfType(rowSource.descriptor))) }
        NotificationsTab.markRead.implement {
            param(0).cast(PROVIDER).call(markRowRead, param(1).cast(rowId.owner), nullObject, int(0), bool(true))
            returnVoid()
        }
        NotificationsTab.sendRead.implement {
            val provider = param(0).cast(PROVIDER)
            newInstance(SERVER_SOURCE).call(readRequest, provider.field(klass(PROVIDER).fieldOfType(Type.Context)), provider.field(klass(PROVIDER).fieldOfType(USER_SESSION)), param(1))
            returnVoid()
        }
        NotificationsTab.remove.implement {
            param(0).cast(PROVIDER).call(removeRow, param(1).cast(rowId.owner))
            returnVoid()
        }
    }
}

/** Adds a button to the tab's toolbar while [setting] is on. Requires [notificationsTab]. */
internal fun PatchRuntime.addTabButton(setting: ToggleSetting, icon: String, label: ExtMethod, tag: ExtMethod) = gate(setting) {
    tabButtons.after {
        addToolbarButton(
            thisObject.field(klass(tabToolbar.owner).fieldOfType(Type.Context)),
            thisObject.field(klass(tabToolbar.owner).fieldOfType(USER_SESSION)),
            call(label), string(icon), call(tag), result.cast("java.util.AbstractCollection"),
        )
    }
}

private val providerCreated = klass(PROVIDER).method("<init>")

// Every tab's toolbar is made here, chosen by name.
private val tabToolbar = method("toolbars") { name("<init>"); strings("JewelToolbarButtons") }
    .point { string("JewelToolbarButtons") }
    .next { invokeDirect { name("<init>") } }
    .callee("tabToolbar")

private val tabButtons = method("notificationsButtons") { inClass(klass(tabToolbar.owner)); params(); returns(Type.List) }

private val tabTap = method("notificationsTap") { inClass(klass(tabToolbar.owner)); params(Type.View, Type.String, Type.String, Type.Int) }

private val readRequest = method("readRequest") { inClass(klass(SERVER_SOURCE)); strings("MSGRJewelNotificationsMarkAsRead") }

private val removeRequest = method("removeRequest") { inClass(klass(SERVER_SOURCE)); strings("MSGRJewelNotificationsMarkAsInvalid") }

private val rowId = removeRequest.point { string("notif_id") }.previous { field { type(Type.String) } }.field("rowId")

private val rowSource = klass("rowSource") { enumConstants("SERVER", "SECURITY_ALERT", "AGGREGATED_JEWEL") }

private val removeRow = method("removeRow") { inClass(klass(PROVIDER)); params(rowId.owner); returns(Type.Void) }

// Row, section for the log, position, and whether to tell the server.
private val markRowRead = method("markRowRead") {
    inClass(klass(PROVIDER))
    param(0, rowId.owner)
    paramCount(4)
    returns(Type.Void)
}

// Updates one row in the list by its id.
private val updateRow = method("updateRow") { inClass(klass(PROVIDER)); params(Type.String, "kotlin.jvm.functions.Function1"); returns(Type.Void) }

private val repositoryOf = updateRow.point { invokeStatic { params(PROVIDER) } }.callee("repositoryOf")

private val readFlow = updateRow.point { invokeInterface { name("getValue"); params() } }.callee("readFlow")

private val swapFlow = updateRow.point { invokeInterface { params(Type.Object, Type.Object); returns(Type.Boolean) } }.callee("swapFlow")

private val rowsFlow = updateRow.field("rowsFlow") { owner(repositoryOf.returnType) }
