// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Messages
import app.reseam.discord.phoenix.discord.Embed
import app.reseam.discord.phoenix.discord.EmbedType
import app.reseam.discord.phoenix.discord.Message

private val EMOJI_OR_STICKER = Regex("^https://(cdn|media)\\.discordapp\\.(com|net)/(emojis|stickers)/")

// The types Discord gives the cards it makes from links. Its other types belong to system messages.
private val LINK_TYPES =
    listOf("article", "audio", "components", "gifv", "image", "link", "post_preview", "tweet", "video").map(::EmbedType)

// Messages without the cards Discord makes from their links, as on RN.
internal object LinkCards {
    init {
        Messages.edit { message ->
            message.embeds.removeAll { it.isLinkCard(message) }
            message.messageSnapshots?.forEach { forward -> forward.message.embeds.removeAll { it.isLinkCard(message = null) } }
        }
    }
}

private val Message.byPerson get() = author.bot != true && webhookId == null

// A rich embed is a bot's own or, for some sites, Discord's card. People can't send embeds, and bots can't
// set a provider or a video. A forward has no [message], since it doesn't say who wrote it.
private fun Embed.isLinkCard(message: Message?): Boolean = when {
    EMOJI_OR_STICKER.containsMatchIn(url.orEmpty()) -> false
    type in LINK_TYPES -> true
    type == EmbedType.RICH -> provider != null || video != null || message?.byPerson == true
    else -> false
}
