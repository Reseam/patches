// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.chat

import app.reseam.discord.bindings.MenuItems
import app.reseam.discord.phoenix.features.bindings.Menus
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordSettings
import app.reseam.patches.discord.core.messageMenu
import app.reseam.patches.discord.phoenix.phoenix
import app.reseam.patches.discord.phoenix.phoenixRuntime

/** A menu row, known by its icons, or by the id of its [label] in Discord's messages when another row has the same icon. */
private class MenuItem(val setting: ToggleSetting, val phoenixAction: String, vararg val icons: String, val label: String? = null)

private val items = listOf(
    MenuItem(DiscordSettings.hideMessageMenuBookmark, "bookmark_save", "BookmarkIcon", "BookmarkOutlineIcon"),
    MenuItem(DiscordSettings.hideMessageMenuReminder, "reminder_create", "ClockIcon"),
    MenuItem(DiscordSettings.hideMessageMenuCreateThread, "create_thread", "ThreadIcon"),
    MenuItem(DiscordSettings.hideMessageMenuForward, "forward", "ForwardingIcon"),
    MenuItem(DiscordSettings.hideMessageMenuApps, "apps", "RobotIcon"),
    MenuItem(DiscordSettings.hideMessageMenuMarkUnread, "mark_unread", "ChatMarkUnreadIcon"),
    MenuItem(DiscordSettings.hideMessageMenuCopyLink, "copy_link", label = "Xrt5Po"),
    MenuItem(DiscordSettings.hideMessageMenuMention, "mention", "AtIcon"),
)

val hideMessageMenuItems = patch(DiscordPatchStrings.hideMessageMenuItems) {
    description(DiscordPatchStrings.hideMessageMenuItemsDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionMessageMenu, *items.map { it.setting }.toTypedArray()))

    execute {
        for (item in items) {
            gate(item.setting) {
                phoenix(Menus.hideMessageAction, item.phoenixAction)
                for (icon in item.icons) {
                    messageMenu.before { param(0).assign(MenuItems.withoutRows(param(0), string(icon))) }
                }
                item.label?.let { label ->
                    messageMenu.before { param(0).assign(MenuItems.withoutLabelledRow(param(0), string(label))) }
                }
            }
        }
    }
}
