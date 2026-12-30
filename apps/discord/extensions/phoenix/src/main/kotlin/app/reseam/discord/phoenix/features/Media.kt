// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Media")

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Messages
import app.reseam.discord.phoenix.bridge.Gate
import app.reseam.discord.phoenix.discord.ApexExperiments
import app.reseam.discord.phoenix.discord.EmbedType
import app.reseam.discord.phoenix.discord.StickerFormatTypes
import app.reseam.discord.phoenix.gateway.CallCreate
import app.reseam.discord.phoenix.gateway.CallDelete
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.Ready
import app.reseam.discord.phoenix.host.Host
import app.reseam.discord.phoenix.host.MediaTranscoder
import app.reseam.discord.phoenix.host.Timing
import app.reseam.discord.phoenix.rest.GetApexExperimentAssignments
import app.reseam.discord.phoenix.rest.ModifyUserSettingsProto
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.loop
import app.reseam.discord.phoenix.ui.src
import app.reseam.discord.protobuf.ProtoField
import app.reseam.discord.protobuf.protoFields
import app.reseam.discord.protobuf.protoMessage
import app.reseam.discord.protobuf.settingsFields
import app.reseam.discord.protobuf.toSettings
import app.reseam.runtime.Export
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONArray

private val ANIMATED_IMAGES = setOf(StickerFormatTypes.APNG, StickerFormatTypes.GIF)
private val ANIMATED_EMOJI = Regex("<a:(\\w+):(\\d+)>")

@Export
fun favoriteAnyMedia(gate: Gate) = gate { FavoriteMedia }

@Export
fun giphySearch(gate: Gate) = gate { GiphySearch }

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
fun staticProfileDecorations(gate: Gate) = gate { StillDecorations }

@Export
fun staticStickers(gate: Gate) = gate {
    Messages.edit { message ->
        message.stickerItems?.filter { it.formatType in ANIMATED_IMAGES }?.forEach { it.formatType = StickerFormatTypes.PNG }
    }
    // Discord's own stickers have no still image, but stand still when they don't loop.
    Views.edit(LOTTIE) { if (src?.contains("/stickers/") == true) loop = false }
}

// The text and images group of the preloaded settings, and in it GIF autoplay and Play animated emoji.
private const val TEXT_AND_IMAGES = 6
private const val GIF_AUTO_PLAY = 11
private const val ANIMATE_EMOJI = 14

// Phoenix saves a settings change as the fields that changed, so a change of GIF autoplay also sets
// Play animated emoji to the same value.
@Export
fun chatAnimationSwitch(gate: Gate) = gate {
    Rest.edit(ModifyUserSettingsProto) { change ->
        if (change.userSettingsProtoType != PRELOADED_SETTINGS) return@edit
        val settings = settingsFields(change.body.settings)
        val group = settings.singleOrNull { it.number == TEXT_AND_IMAGES } ?: return@edit
        val fields = protoFields(group.value)
        val gif = fields.lastOrNull { it.number == GIF_AUTO_PLAY } ?: return@edit
        val linked = fields.filter { it.number != ANIMATE_EMOJI } + ProtoField(ANIMATE_EMOJI, gif.type, gif.value)
        val changed = settings.map { if (it === group) ProtoField(it.number, it.type, protoMessage(linked)) else it }
        change.body.settings = changed.toSettings()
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

@Export
fun betterStreamQuality(gate: Gate) = LocalNitro.enableFor(gate, LocalNitro.STREAM_MID_QUALITY, LocalNitro.STREAM_HIGH_QUALITY)

// Phoenix asks Java to transcode an upload at a quality preset; this asks for Nitro's.
@Export
fun betterVideoQuality(gate: Gate) = gate {
    Host.edit(MediaTranscoder.TranscodeVideo) { it.config.quality = HIGH_QUALITY }
    Host.edit(MediaTranscoder.VideoEncodingSupport) { it.config.quality = HIGH_QUALITY }
}

@Export
fun uploadOriginalMedia(gate: Gate) = gate { OriginalMedia }

// The murmur3 hash of apex experiment 2026-08-video-guard, whose control keeps camera and screen share on.
private const val VIDEO_GUARD = 3022613762L
private const val CONTROL = 0
private const val VARIANT = 1
private const val TRACKED = 4

@Export
fun allowRegionBlockedVideo(gate: Gate) = gate {
    Gateway.edit(Ready) { ready -> ready.apexExperiments?.let(::videoGuardControl) }
    Rest.onResponse(GetApexExperimentAssignments) { videoGuardControl(it.body) }
}

private fun videoGuardControl(experiments: ApexExperiments) {
    experiments.assignments.values.flatMap { it.values }.flatMap { it.assignments }.filterIsInstance<JSONArray>()
        .filter { it.getLong(0) == VIDEO_GUARD }
        .forEach { row ->
            row.put(VARIANT, CONTROL)
            while (row.length() > TRACKED) row.remove(TRACKED)
        }
}
