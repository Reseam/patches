// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.chat.bindings.ProfileMenu
import app.reseam.messenger.settings.ConversationSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.IMMUTABLE_LIST
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val hideProfileMenuItems = patch(MessengerPatchStrings.hideProfileMenuItems) {
    description(MessengerPatchStrings.hideProfileMenuItemsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Conversations, MessengerStrings.sectionConversations, ConversationSettings.hideProfileMenuItems, ConversationSettings.chooseProfileMenuItems))

    execute {
        onAction(ConversationSettings.chooseProfileMenuItems) { ProfileMenu.chooseProfileMenuItems(activity) }
        // Removing rows before the menu is built keeps its positions right; with one row left Messenger runs it directly.
        senderTileMenu.before { param(3).assign(ProfileMenu.withoutHidden(param(3), param(0), param(2)).cast(IMMUTABLE_LIST)) }

        val message = senderTileMenu.parameterTypes[2]
        val row = klass(removeFromGroupRow.classDef.interfaces.first())
        val title = method("profileRowTitle") { inClass(row); params(Type.Context, message); returns(Type.String) }
        ProfileMenu.rowTitle.implement {
            returnValue(param(0).cast(row.descriptor).callInterface(row.descriptor, title.name, title.proto, param(1), param(2).cast(message)))
        }
    }
}

private val senderTileMenu = method("senderTileMenu") {
    returns(Type.Void)
    paramCount(4)
    param(0, Type.View)
    param(1, "com.facebook.mig.scheme.interfaces.MigColorScheme")
    param(3, IMMUTABLE_LIST)
    calls { name("add"); params(Type.Int, Type.Int, Type.Int, "java.lang.CharSequence") }
}

private val removeFromGroupRow = klass("removeFromGroupRow") { strings("RemoveFromGroupMenuItem") }
