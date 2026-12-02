// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.inbox

import app.reseam.messenger.settings.ChatMenuSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.disablePlugin
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.pluginOverrides
import app.reseam.patches.messenger.core.signatureCheck

private const val MENU_ITEMS = "com.facebook.messaging.threadlist.threaditemmenu.plugins"

// Each item of the menu of chats is a plugin; the red variants show where Messenger asks to confirm.
private val CHAT_MENU_ITEMS = mapOf(
    ChatMenuSettings.hideMarkAsRead to listOf("core.markreadmenuitem.MarkReadMenuItemImplementation"),
    ChatMenuSettings.hideMarkAsUnread to listOf("core.markunreadmenuitem.MarkUnreadMenuItemImplementation"),
    ChatMenuSettings.hidePin to listOf("core.pinmenuitem.PinMenuItemImplementation"),
    ChatMenuSettings.hideUnpin to listOf("core.unpinmenuitem.UnpinMenuItemImplementation"),
    ChatMenuSettings.hideArchive to listOf(
        "core.archivemenuitem.ArchiveMenuItemImplementation",
        "folders.unarchivemenuitem.unarchivemenuitemimplementation.UnarchiveMenuItemImplementation",
    ),
    ChatMenuSettings.hideDelete to listOf("core.deletemenuitem.DeleteMenuItemImplementation", "core.reddeletemenuitem.RedDeleteMenuItemImplementation"),
    ChatMenuSettings.hideLeave to listOf("messenger.leavemenuitem.LeaveMenuItemImplementation", "messenger.redleavemenuitem.RedLeaveMenuItemImplementation"),
)

val hideChatMenuItems = patch(MessengerPatchStrings.hideChatMenuItems) {
    description(MessengerPatchStrings.hideChatMenuItemsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, pluginOverrides)
    settings(messengerSettings, section(MessengerSettingsPages.Chats, MessengerStrings.sectionChatMenu, *CHAT_MENU_ITEMS.keys.toTypedArray(), ChatMenuSettings.hideSelectChats))

    execute {
        CHAT_MENU_ITEMS.forEach { (setting, items) -> items.forEach { disablePlugin("$MENU_ITEMS.$it", setting) } }
        disablePlugin(
            "com.facebook.messaging.threadlist.multiselect.plugins.folder.multiselectmenuitem.MultiSelectMenuItemImplementation",
            ChatMenuSettings.hideSelectChats,
        )
    }
}
