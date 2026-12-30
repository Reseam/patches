// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Premium")

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Phoenix
import app.reseam.discord.phoenix.bridge.Gate
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilityId
import app.reseam.discord.phoenix.ui.accessibilityLabel
import app.reseam.discord.phoenix.ui.scale
import app.reseam.discord.phoenix.ui.uri
import app.reseam.discord.phoenix.ui.view
import app.reseam.discord.settings.DiscordSettings
import app.reseam.runtime.Export
import java.net.URLEncoder

private val LOCK = icon("ic_mana_lock")

// The sheet that writes into the message box. The reaction picker shows the same emojis, but a reaction can't be a link.
private val CHAT_PICKER = view { accessibilityId("xp-sheet") }
private val ChatEmoji = CustomEmoji.where(view { within(CHAT_PICKER) })
private val STICKER_IMAGE = Regex("^(https://media\\.discordapp\\.net/stickers/\\d+\\.(?:png|gif|webp))\\?")

@Export
fun premiumAppIcons(gate: Gate) = gate { AppIcons }

@Export
fun localFavorites() = Phoenix.ungated { FavoriteChannels }

@Export
fun localThemes(gate: Gate) = LocalNitro.enableFor(gate, LocalNitro.CLIENT_THEMES)

// A locked emoji goes into the message as a link to its image, pasted the way Discord takes pasted text.
@Export
fun freemoji(gate: Gate) = gate {
    Pasting
    Views.on(ChatEmoji, "press") { cell, id, _ ->
        if (!cell.isLocked) return@on true
        val name = cell.accessibilityLabel!!
        val animated = cell.find(IMAGE)?.uri?.contains("animated=true") == true
        val url = "https://cdn.discordapp.com/emojis/$id.webp?size=48&name=${URLEncoder.encode(name, "UTF-8")}" + if (animated) "&animated=true" else ""
        // The space keeps the next link apart, without which Discord shows only the first one's picture.
        Pasting.paste(cell, "[$name]($url) ")
        false
    }
}

// A locked sticker goes into the message as a link to its image; Lottie stickers have none and stay locked.
@Export
fun stickerLinks(gate: Gate) = gate {
    Pasting
    Views.on(Sticker, "press") { cell, _, _ ->
        if (!cell.isLocked) return@on true
        val image = cell.find(view { matching(IMAGE); has(View::scale, "fit") })?.uri
        val url = image?.let(STICKER_IMAGE::find)?.groupValues?.get(1) ?: return@on true
        val link = "$url?size=256"
        Pasting.paste(cell, if (DiscordSettings.plainStickerLinks.value) link else "[${cell.accessibilityLabel!!}]($link)")
        false
    }
}

// A cell has a lock of its own, or its whole section has one, whose rows start with the section's tint instead of a cell.
private val View.isLocked get() = find(LOCK) != null || parent!!.children.first().accessibilityId == null
