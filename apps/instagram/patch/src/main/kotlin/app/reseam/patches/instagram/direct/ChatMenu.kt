// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.direct

import app.reseam.instagram.inbox.bindings.HiddenChats
import app.reseam.instagram.settings.PrivacySettings
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.enumConstant
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.reserveLocal
import app.reseam.patch.settings.gate
import app.reseam.patches.instagram.core.DRAWABLE
import app.reseam.patches.instagram.core.THREAD_KEY
import app.reseam.patches.instagram.core.drawableId
import app.reseam.patches.instagram.core.userId

internal fun PatchRuntime.addHideToChatMenu() {
    val hideIcon = drawableId("instagram_eye_off_outline_24")
    val showIcon = drawableId("instagram_eye_outline_24")
    val rowAction = chatMenu.reserveLocal("rowAction", Type.Object)
    gate(PrivacySettings.hideChats) {
        chatMenu.before {
            val actions = paramOfType(Type.List)
            actions.assign(HiddenChats.withHideAction(actions, staticField(hideAction), chatId(paramOfType(THREAD_KEY))))
        }
        chatMenuLabels.after { HiddenChats.labelHideAction(result, param(2), staticField(hideAction), param(1).field(userId)) }
        rowIconChoice.before { local(rowAction).assign(capture("action")) }
        chatMenuRow.before {
            whenEqual(local(rowAction), staticField(hideAction)) {
                val menu = paramOfType(chatMenuAction.owner)
                capture("icon").assign(HiddenChats.hideActionIcon(menu.fieldOfType(Type.Context), int(hideIcon), int(showIcon), accountOf(menu)))
            }
        }
        chatMenuAction.before {
            whenEqual(paramOfType(chatAction.descriptor), staticField(hideAction)) {
                HiddenChats.toggle(chatId(paramOfType(THREAD_KEY)), accountOf(paramOfType(chatMenuAction.owner)))
                returnVoid()
            }
        }
    }
}

private val chatMenuAction = method("chatMenuAction") { strings("inbox_thread_long_press") }

private val chatAction get() = klass(chatMenuAction.parameterTypes[3])

// Instagram declares this action and adds it to no menu.
private val hideAction get() = chatAction.enumConstant("LAUNCH_INTEROP_UPGRADE_FLOW")

private val chatMenuLabels = method("chatMenuLabels") {
    inClass(klass(chatMenuAction.owner))
    returns("java.lang.String[]")
}

private val chatMenu = method("chatMenu") {
    inClass(klass(chatMenuAction.owner))
    calls(chatMenuLabels)
    hasParam(THREAD_KEY)
}

private val rowIconChoice = chatMenu.point { invokeVirtual { name("ordinal") } }.captureArgumentAs("action", 0)

private val chatMenuRow = rowIconChoice
    .next { invokeDirect { name("<init>"); hasParam(DRAWABLE) } }
    .captureArgumentAs("icon", 1, DRAWABLE)
