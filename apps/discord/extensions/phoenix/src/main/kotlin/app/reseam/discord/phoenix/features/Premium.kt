// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Premium")

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.bridge.Gate
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilityLabel
import app.reseam.discord.phoenix.ui.record
import app.reseam.discord.phoenix.ui.scale
import app.reseam.discord.phoenix.ui.uri
import app.reseam.discord.phoenix.ui.view
import app.reseam.discord.phoenix.wire
import app.reseam.discord.settings.DiscordSettings
import app.reseam.runtime.Export
import java.net.URLEncoder

private val LOCKED = icon("ic_mana_lock")
private val LockedEmoji = CustomEmoji.where(view { contains(LOCKED) })
private val LockedSticker = Sticker.where(view { contains(LOCKED) })
private val STICKER_IMAGE = Regex("^(https://media\\.discordapp\\.net/stickers/\\d+\\.(?:png|gif|webp))\\?")

@Export
fun premiumAppIcons(gate: Gate) = gate { AppIcons }

@Export
fun localThemes(gate: Gate) = LocalNitro.enableFor(gate, LocalNitro.CLIENT_THEMES)

// A locked emoji goes into the message as a link to its image, pasted the way Discord takes pasted text.
@Export
fun freemoji(gate: Gate) = gate {
    Views.on(LockedEmoji, "press") { cell, id, _ ->
        val name = cell.accessibilityLabel!!
        val animated = cell.find(IMAGE)?.uri?.contains("animated=true") == true
        val url = "https://cdn.discordapp.com/emojis/$id.webp?size=48&name=${URLEncoder.encode(name, "UTF-8")}" + if (animated) "&animated=true" else ""
        paste("[$name]($url)")
        false
    }
}

// A locked sticker goes into the message as a link to its image; Lottie stickers have none and stay locked.
@Export
fun stickerLinks(gate: Gate) = gate {
    Views.on(LockedSticker, "press") { cell, _, _ ->
        val image = cell.find(view { matching(IMAGE); has(View::scale, "fit") })?.uri
        val url = image?.let(STICKER_IMAGE::find)?.groupValues?.get(1) ?: return@on true
        val link = "$url?size=256"
        paste(if (DiscordSettings.plainStickerLinks.value) link else "[${cell.accessibilityLabel!!}]($link)")
        false
    }
}

// Into the composer the way Discord takes pasted text, at its cursor.
private fun paste(text: String) = Views.all(COMPOSER).forEach { Views.send(it, "pasteText", record("text" to wire(text))) }
