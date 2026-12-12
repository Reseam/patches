// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.premium

import app.reseam.discord.bindings.StickerLinks
import app.reseam.discord.phoenix.features.bindings.Premium
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.function
import app.reseam.patch.patch
import app.reseam.patch.settings.enabledWhile
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patch.settings.valueOf
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordModules
import app.reseam.patches.discord.core.discordSettings
import app.reseam.patches.discord.phoenix.phoenix
import app.reseam.patches.discord.phoenix.phoenixRuntime

val stickerLinks = patch(DiscordPatchStrings.stickerLinks) {
    description(DiscordPatchStrings.stickerLinksDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules, phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionNitro, DiscordSettings.stickerLinks, DiscordSettings.plainStickerLinks))

    execute {
        enabledWhile(DiscordSettings.plainStickerLinks, DiscordSettings.stickerLinks)
        gate(DiscordSettings.stickerLinks) {
            phoenix(Premium.stickerLinks)
            getStickerSendability.after {
                returnValue(StickerLinks.sendability(result, param(0), param(2)))
            }
            sendStickers.before {
                val content = StickerLinks.withStickerLinks(param(0), param(1), param(2), valueOf(DiscordSettings.plainStickerLinks))
                param(1).assign(StickerLinks.unlinkedStickers(param(0), param(1)))
                param(2).assign(content)
            }
        }
    }
}

private val getStickerSendability = function {
    name("getStickerSendability")
    strings("SENDABLE_WITH_PREMIUM", "USE_EXTERNAL_STICKERS")
    paramCount(3)
}

private val getStickerAssetUrl = function {
    name("")
    strings("STICKER_ASSET", "getBestMediaProxySize", "getForceSdrEmojisStickersConfig")
    paramCount(1)
}

private val sendStickers = function {
    name("sendStickers")
    strings("_sendMessage", "stickerIds")
    paramCount(2)
}
