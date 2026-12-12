// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.layout

import app.reseam.discord.bindings.ProfileUpsell
import app.reseam.discord.bindings.SettingsRow
import app.reseam.discord.phoenix.features.bindings.Layout
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.function
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.bundle.moduleExports
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordSettings
import app.reseam.patches.discord.core.profileUpsellCard
import app.reseam.patches.discord.core.settingRows
import app.reseam.patches.discord.phoenix.phoenix
import app.reseam.patches.discord.phoenix.phoenixRuntime

val hideShopEntry = patch(DiscordPatchStrings.hideShopEntry) {
    description(DiscordPatchStrings.hideShopEntryDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionLayout, DiscordSettings.hideShopEntry))

    execute {
        gate(DiscordSettings.hideShopEntry) {
            phoenix(Layout.hideShopEntry)
            shopEntryButton.alwaysReturnNull()
            profileUpsellCard.after { returnValue(ProfileUpsell.withoutButton(result, string("ShopIcon"))) }
            settingRows.after { SettingsRow.withoutRow(moduleExports, string("COLLECTIBLES_SHOP")) }
        }
    }
}

private val shopEntryButton = function {
    name("CollectiblesShopEntryButton")
    strings("COLLECTIBLES_SHOP_ENTRY_MARKETING", "navigateToShop")
    paramCount(1)
}
