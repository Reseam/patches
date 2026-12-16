// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.chat

import app.reseam.discord.bindings.MenuItems
import app.reseam.discord.bindings.Translate
import app.reseam.discord.phoenix.features.bindings.Chat
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.discord.translate.bindings.TranslatePackage
import app.reseam.patch.function
import app.reseam.patch.patch
import app.reseam.patch.settings.addReactPackage
import app.reseam.patch.settings.enabledWhile
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.createMessageContent
import app.reseam.patches.discord.core.discordModules
import app.reseam.patches.discord.core.discordSettings
import app.reseam.patches.discord.core.messageMenu
import app.reseam.patches.discord.core.messageMenuSheet
import app.reseam.patches.discord.core.reactPackageList
import app.reseam.patches.discord.phoenix.phoenix
import app.reseam.patches.discord.phoenix.phoenixRuntime

val translateMessages = patch(DiscordPatchStrings.translateMessages) {
    description(DiscordPatchStrings.translateMessagesDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules, messageMenuSheet, phoenixRuntime)
    settings(
        discordSettings,
        section(
            DiscordStrings.sectionChat,
            DiscordSettings.translateMessages,
            DiscordSettings.messageTranslator,
            DiscordSettings.aiTranslatorModel,
            DiscordSettings.aiTranslatorKey,
            DiscordSettings.aiTranslatorAddress,
        ),
    )

    execute {
        enabledWhile(DiscordSettings.messageTranslator, DiscordSettings.translateMessages)
        enabledWhile(DiscordSettings.aiTranslatorModel, DiscordSettings.translateMessages)
        enabledWhile(DiscordSettings.aiTranslatorKey, DiscordSettings.translateMessages)
        enabledWhile(DiscordSettings.aiTranslatorAddress, DiscordSettings.translateMessages)
        gate(DiscordSettings.translateMessages) {
            phoenix(Chat.translateMessages)
            reactPackageList.after { addReactPackage(result, TranslatePackage.addTo) }
            createMessageContent.before { param(0).assign(Translate.createMessageContent(param(0))) }
            useRowManager.after { Translate.useRowManager(param(0), result) }
            messageMenu.before { param(0).assign(Translate.render(param(0), MenuItems.shownSheet())) }
        }
    }
}

private val useRowManager = function {
    name("useRowManager")
    strings("rowGenerator", "animatingStickerMessageIdRef")
    paramCount(1)
}
