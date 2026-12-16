// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.discord.PremiumType
import app.reseam.discord.phoenix.discord.User
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.Ready
import app.reseam.discord.phoenix.gateway.UserUpdate
import app.reseam.discord.phoenix.host.Host
import app.reseam.discord.phoenix.host.MediaPicker
import app.reseam.discord.phoenix.host.MediaTranscoder
import app.reseam.discord.phoenix.host.event.Described
import app.reseam.discord.phoenix.host.event.Transcode
import java.util.concurrent.ConcurrentHashMap

private const val MB = 1024L * 1024
private const val JPEG = "image/jpeg"

// Phoenix uploads what Java's transcoder gives back, so this gives back the original. Nitro accounts can pick
// files over their limit, which Discord counts on compressing.
internal object OriginalMedia {
    private class Photo(val file: ByteArray) {
        @Volatile var size: Pair<Int?, Int?>? = null
    }

    private val photos = ConcurrentHashMap<Int, Photo>()

    @Volatile private var uploadLimit = 20 * MB

    init {
        Gateway.edit(Ready) { uploadLimit = uploadLimitOf(it.user) }
        Gateway.edit(UserUpdate) { uploadLimit = uploadLimitOf(it) }
        Host.edit(MediaTranscoder.DecodeImage) { if (it.contentType == JPEG) photos[it.id] = Photo(it.payload) }
        Host.onEvent(Transcode) { if (it.error == null) photos[it.id]?.size = it.width to it.height else photos.remove(it.id) }
        Host.edit(MediaTranscoder.Cancel) { photos.remove(it.id) }
        Host.take(MediaTranscoder.EncodeImage) { encode ->
            val photo = photos.remove(encode.id) ?: return@take false
            // Another size is a resize Discord means, such as an avatar's.
            val isResize = photo.size != encode.width to encode.height
            if (isResize || photo.file.size > uploadLimit) return@take false
            Host.send(Transcode(id = encode.id, payload = photo.file))
            true
        }
        Host.take(MediaTranscoder.TranscodeVideo) { video ->
            Host.request(MediaPicker.Describe, Described, Described::id, { id -> MediaPicker.Describe(id, listOf(video.file)) }) { described ->
                // Discord leaves out a file whose size its provider doesn't tell.
                val size = described.files.singleOrNull()?.size
                if (size != null && size <= uploadLimit) Host.send(Transcode(id = video.id, handle = video.file, size = size))
                else Host.call(MediaTranscoder.TranscodeVideo, video)
            }
            true
        }
    }

    // Discord is raising Nitro's limit to 1 GB account by account, so this is the least each plan has.
    private fun uploadLimitOf(user: User) = when (user.premiumType) {
        PremiumType.TIER_2 -> 500 * MB
        PremiumType.TIER_1, PremiumType.TIER_3 -> 50 * MB
        else -> 20 * MB
    }
}
