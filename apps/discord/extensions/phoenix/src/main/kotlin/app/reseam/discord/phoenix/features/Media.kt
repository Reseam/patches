// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Media")

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Messages
import app.reseam.discord.phoenix.bridge.Gate
import app.reseam.discord.phoenix.discord.EmbedType
import app.reseam.discord.phoenix.discord.StickerFormatTypes
import app.reseam.discord.phoenix.gateway.CallCreate
import app.reseam.discord.phoenix.gateway.CallDelete
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.host.Host
import app.reseam.discord.phoenix.host.MediaTranscoder
import app.reseam.discord.phoenix.host.Timing
import app.reseam.runtime.Export
import java.util.concurrent.ConcurrentHashMap

private val ANIMATED_EMOJI = Regex("<a:(\\w+):(\\d+)>")

@Export
fun staticChatEmoji(gate: Gate) = gate {
    Messages.edit { it.content = ANIMATED_EMOJI.replace(it.content, "<:$1:$2>") }
}

@Export
fun staticChatGifs(gate: Gate) = gate {
    Messages.edit { message ->
        message.embeds.filter { it.type == EmbedType.GIFV }.forEach { gif ->
            gif.type = EmbedType.IMAGE
            gif.image = gif.thumbnail
            gif.video = null
        }
    }
}

@Export
fun staticStickers(gate: Gate) = gate {
    Messages.edit { message ->
        message.stickerItems?.filter { it.formatType == StickerFormatTypes.APNG }?.forEach { it.formatType = StickerFormatTypes.PNG }
    }
}

private const val CALL_IDLE_MS = 180_000L

// Phoenix leaves a DM call nobody joins on a three minute host timer it sets during the call, so
// during a call that timer is never set.
@Export
fun disableCallIdle(gate: Gate) {
    val calls = ConcurrentHashMap.newKeySet<String>()
    Gateway.edit(CallCreate) { calls += it.channelId }
    Gateway.edit(CallDelete) { calls -= it.channelId }
    gate { Host.on(Timing.Set) { timer -> calls.isEmpty() || timer.delay != CALL_IDLE_MS } }
}

private const val HIGH_QUALITY = "high"

// Phoenix asks Java to transcode an upload at a quality preset; this asks for Nitro's.
@Export
fun betterVideoQuality(gate: Gate) = gate {
    Host.edit(MediaTranscoder.TranscodeVideo) { it.config.quality = HIGH_QUALITY }
    Host.edit(MediaTranscoder.VideoEncodingSupport) { it.config.quality = HIGH_QUALITY }
}
