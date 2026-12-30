// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.premium

import app.reseam.discord.bindings.Freemoji
import app.reseam.discord.phoenix.features.bindings.Premium
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.function
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordModules
import app.reseam.patches.discord.core.discordSettings
import app.reseam.patches.discord.phoenix.phoenix
import app.reseam.patches.discord.phoenix.phoenixRuntime

val freemoji = patch(DiscordPatchStrings.freemoji) {
    description(DiscordPatchStrings.freemojiDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules, phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionNitro, DiscordSettings.freemoji))

    execute {
        gate(DiscordSettings.freemoji) {
            phoenix(Premium.freemoji)
            canUseEmojisEverywhere.before { whenFalse(Freemoji.isCheckingRealNitro()) { returnTrue() } }
            canUseAnimatedEmojis.before { whenFalse(Freemoji.isCheckingRealNitro()) { returnTrue() } }
            getEmojiUnavailableReason.before { Freemoji.checkRealNitro(param(0)) }
            getEmojiUnavailableReason.after {
                returnValue(Freemoji.unlessNitroLocked(result, param(0)))
            }
            parseMessage.before { Freemoji.beginParse() }
            parseMessage.after { returnValue(Freemoji.withEmojiLinks(result)) }
        }
    }
}

private val canUseEmojisEverywhere = function {
    name("canUseEmojisEverywhere")
    strings("EMOJIS_EVERYWHERE", "canUserUse")
    paramCount(1)
}

private val canUseAnimatedEmojis = function {
    name("canUseAnimatedEmojis")
    strings("ANIMATED_EMOJIS", "canUserUse")
    paramCount(1)
}

private val getEmojiUnavailableReason = function {
    name("getEmojiUnavailableReason")
    strings("bypassPremiumEmojiEntitlement", "canUseAnimatedEmojis", "canUseEmojisEverywhere")
    paramCount(1)
}

private val parseMessage = function {
    name("parse")
    strings("translateInlineEmojiToSurrogates", "content")
    paramCount(2)
}
