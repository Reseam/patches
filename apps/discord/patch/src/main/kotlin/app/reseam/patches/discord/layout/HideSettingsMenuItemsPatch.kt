// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.layout

import app.reseam.discord.bindings.SettingsRow
import app.reseam.discord.phoenix.features.bindings.Menus
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.bundle.moduleExports
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordSettings
import app.reseam.patches.discord.core.settingRows
import app.reseam.patches.discord.phoenix.phoenix
import app.reseam.patches.discord.phoenix.phoenixRuntime

private val rows = listOf(
    DiscordSettings.hideSettingsMenuFamilyCenter to "FAMILY_CENTER",
    DiscordSettings.hideSettingsMenuClips to "CLIPS",
    DiscordSettings.hideSettingsMenuScanQrCode to "SCAN_QR_CODE",
    DiscordSettings.hideSettingsMenuSupport to "SUPPORT",
    DiscordSettings.hideSettingsMenuAcknowledgements to "ACKNOWLEDGEMENTS",
    DiscordSettings.hideSettingsMenuWhatsNew to "CHANGE_LOG",
)

val hideSettingsMenuItems = patch(DiscordPatchStrings.hideSettingsMenuItems) {
    description(DiscordPatchStrings.hideSettingsMenuItemsDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionSettingsMenu, *rows.map { it.first }.toTypedArray()))

    execute {
        for ((setting, key) in rows) {
            gate(setting) {
                phoenix(Menus.hideSettingsRow, key)
                settingRows.after { SettingsRow.withoutRow(moduleExports, string(key)) }
            }
        }
    }
}
