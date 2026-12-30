// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.notifications

import app.reseam.facebook.notifications.bindings.NotificationsTab
import app.reseam.meta.bindings.ClearNotifications
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.literal
import app.reseam.patch.enumConstant
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.proto
import app.reseam.patch.reserveLocal
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FB_USER_SESSION
import app.reseam.patches.facebook.core.IMMUTABLE_LIST

private const val LISTENABLE_FUTURE = "com.google.common.util.concurrent.ListenableFuture"
private const val CLICK_LISTENER = "android.view.View\$OnClickListener"

// The Notifications tab: its toolbar, its list, and Facebook's own calls to mark everything and to remove a row.
val notificationsTab = patch {
    compatibleWith(FACEBOOK)

    execute {
        val hasMarkAll = toolbar.reserveLocal("hasMarkAll", Type.Boolean)
        markAllShown.captureAs("shown").after { local(hasMarkAll).assign(capture("shown")) }
        // Facebook replaces the whole set of buttons each time it adds one, so ours go in last, after its own.
        val bar = setButtons.owner
        toolbar.point { invokeVirtual { hasParam(bar) } }.captureArgumentAs("bar", 1).before {
            val buttons = NotificationsTab.withButtons(capture("bar").field(klass(bar).fieldOfType(IMMUTABLE_LIST)), param(0), param(2), local(hasMarkAll))
            whenNotNull(buttons) { capture("bar").call(setButtons, buttons.cast(IMMUTABLE_LIST)) }
        }
        optionRequest.point { invokeStatic { paramCount(3); hasParam(LISTENABLE_FUTURE) } }
            .captureArgumentAs("answer", 2)
            .before { ClearNotifications.removalSent(capture("answer")) }

        NotificationsTab.newButton.implement {
            val button = newInstance(buttonLabel.owner)
            button.set(buttonLabel, param(0))
            button.set(buttonTag, param(2))
            val icons = staticField(iconEnum.enumConstant("TRASH")).callVirtual("java.lang.Enum", "getDeclaringClass", proto("java.lang.Class"))
            val icon = callStatic("java.lang.Enum", "valueOf", proto("java.lang.Enum", "java.lang.Class", Type.String), icons, param(1))
            button.set(buttonIcon, newInstance(iconInit.owner, iconInit.proto, icon.cast(iconEnum.descriptor)))
            button.set(klass(buttonLabel.owner).fieldOfType(CLICK_LISTENER), param(3))
            returnValue(newInstance(buttonInit.owner, buttonInit.proto, button))
        }
        NotificationsTab.markAll.implement {
            newInstance(markAll.owner).call(markAll, param(0).cast(FB_USER_SESSION), param(1))
            returnVoid()
        }
        NotificationsTab.listOf.implement {
            val list = call(listLookup.callee(), param(0).cast(listLookup.callee().parameterTypes[0]), int(listLookup.writer(1).instruction.literal!!.toInt()))
            whenInstanceOf(list, removableList.descriptor) { returnValue(list) }
            returnNull()
        }
        NotificationsTab.rows.implement { returnValue(param(0).cast(readRows.owner).callInterface(readRows.owner, readRows.name, readRows.proto)) }
        NotificationsTab.drop.implement {
            param(0).cast(readRows.owner).callInterface(readRows.owner, dropRows.name, dropRows.proto, param(1).cast(PREDICATE), string("reseam"))
            returnVoid()
        }
        NotificationsTab.idOf.implement { returnValue(param(0).cast(rowId.owner).callInterface(rowId.owner, rowId.name, rowId.proto)) }
        NotificationsTab.optionSets.implement {
            whenInstanceOf(param(0), rowId.owner) { returnValue(param(0).cast(rowId.owner).callInterface(rowId.owner, readOptionSets.name, readOptionSets.proto)) }
            returnNull()
        }
        NotificationsTab.options.implement {
            val set = param(0).cast(optionSet.owner).call(optionSet)
            whenNull(set) { returnNull() }
            returnValue(set.call(readOptions))
        }
        NotificationsTab.actionOf.implement {
            val action = param(0).cast(optionAction.owner).callInterface(optionAction.owner, optionAction.name, optionAction.proto)
            whenNull(action) { returnNull() }
            returnValue(action.call(actionName))
        }
        NotificationsTab.serverActionOf.implement {
            returnValue(param(0).cast(readString.owner).call(readString, int("server_action".hashCode())))
        }
        NotificationsTab.send.implement {
            val sender = newInstance(sendOption.owner, proto(Type.Void, Type.Context), param(1))
            call(sendOption, param(0).cast(FB_USER_SESSION), sender, param(2).cast(rowId.owner), param(3), string("MAIN_SURFACE"), nullObject)
            returnVoid()
        }
    }
}
