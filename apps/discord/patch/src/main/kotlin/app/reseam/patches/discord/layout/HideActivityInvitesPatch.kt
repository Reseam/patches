// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.layout

import app.reseam.discord.phoenix.features.bindings.Layout
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.createMessageContent
import app.reseam.patches.discord.core.discordSettings
import app.reseam.patches.discord.phoenix.phoenix
import app.reseam.patches.discord.phoenix.phoenixRuntime

val hideActivityInvites = patch(DiscordPatchStrings.hideActivityInvites) {
    description(DiscordPatchStrings.hideActivityInvitesDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionLayout, DiscordSettings.hideActivityInvites))

    execute {
        gate(DiscordSettings.hideActivityInvites) {
            phoenix(Layout.hideActivityInvites)
            createMessageContent.setArgument(0, "options.renderActivityInstanceEmbed", false)
            createMessageContent.setArgument(0, "options.renderActivityInviteEmbed", false)
        }
    }
}

