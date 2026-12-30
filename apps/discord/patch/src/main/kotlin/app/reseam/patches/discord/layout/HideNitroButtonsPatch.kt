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

val hideNitroButtons = patch(DiscordPatchStrings.hideNitroButtons) {
    description(DiscordPatchStrings.hideNitroButtonsDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionLayout, DiscordSettings.hideNitroButtons))

    execute {
        gate(DiscordSettings.hideNitroButtons) {
            phoenix(Layout.hideNitroButtons)
            premiumFeatureUpsellPill.alwaysReturnNull()
            nitroUpsellButton.alwaysReturnNull()
            profileUpsellCard.after { returnValue(ProfileUpsell.withoutButton(result, string("NitroWheelIcon"))) }
            settingRows.after { SettingsRow.withoutRow(moduleExports, string("PREMIUM")) }
            profileBar.after { returnValue(ProfileUpsell.withoutNitroButton(result)) }
        }
    }
}

private val premiumFeatureUpsellPill = function {
    name("PremiumFeatureUpsellPill")
    strings("featureName", "usePremiumUpsellConfig")
    paramCount(1)
}

private val nitroUpsellButton = function {
    name("NitroUpsellButton")
    strings("NitroWheelIcon", "shiny")
    paramCount(1)
}

private val profileBar = function {
    name("YouBannerDecorations")
    strings("navigateToPremium", "NitroWheelIcon")
    paramCount(1)
}
