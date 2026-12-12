// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.chat

import app.reseam.discord.bindings.MenuItems
import app.reseam.discord.bindings.Reviews
import app.reseam.discord.phoenix.features.bindings.Chat
import app.reseam.discord.reviews.bindings.ReviewsPackage
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.addReactPackage
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordModules
import app.reseam.patches.discord.core.discordSettings
import app.reseam.patches.discord.core.messageMenu
import app.reseam.patches.discord.core.messageMenuSheet
import app.reseam.patches.discord.core.reactPackageList
import app.reseam.patches.discord.phoenix.phoenix
import app.reseam.patches.discord.phoenix.phoenixRuntime

val reviewDb = patch(DiscordPatchStrings.reviewDb) {
    description(DiscordPatchStrings.reviewDbDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules, messageMenuSheet, phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionChat, DiscordSettings.reviewDb))

    execute {
        gate(DiscordSettings.reviewDb) {
            phoenix(Chat.reviewDb)
            reactPackageList.after { addReactPackage(result, ReviewsPackage.addTo) }
            messageMenu.before { param(0).assign(Reviews.render(param(0), MenuItems.shownSheet())) }
        }
    }
}
