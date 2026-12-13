// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.chat

import app.reseam.discord.bindings.MenuItems
import app.reseam.discord.phoenix.features.bindings.Menus
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.function
import app.reseam.patch.patch
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordSettings
import app.reseam.patches.discord.phoenix.phoenix
import app.reseam.patches.discord.phoenix.phoenixRuntime

private class UploadItem(val setting: ToggleSetting, val icon: String, vararg val phoenixIcons: String)

private val items = listOf(
    UploadItem(DiscordSettings.hideUploadMenuPoll, "PollsIcon", "ic_mana_polls"),
    UploadItem(DiscordSettings.hideUploadMenuThread, "ThreadIcon", "ic_mana_thread", "ic_mana_thread_plus"),
    UploadItem(DiscordSettings.hideUploadMenuApps, "AppsIcon", "ic_mana_apps"),
)

val hideUploadMenuItems = patch(DiscordPatchStrings.hideUploadMenuItems) {
    description(DiscordPatchStrings.hideUploadMenuItemsDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionUploadMenu, *items.map { it.setting }.toTypedArray()))

    execute {
        for (item in items) {
            gate(item.setting) {
                item.phoenixIcons.forEach { phoenix(Menus.hideUploadMenuItem, it) }
                uploadMenuItems.after { returnValue(MenuItems.withoutItems(result, string(item.icon))) }
            }
        }
    }
}

private val uploadMenuItems = function {
    name("")
    strings("onPollsPress", "onThreadPress", "onAppsPress")
    paramCount(0)
}
