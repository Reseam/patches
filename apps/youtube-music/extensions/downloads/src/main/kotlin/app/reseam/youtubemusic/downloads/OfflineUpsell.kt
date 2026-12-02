// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("OfflineUpsell")

package app.reseam.youtubemusic.downloads

import android.net.Uri
import android.util.Base64
import app.reseam.runtime.Export
import app.reseam.youtube.core.Proto

internal const val OFFLINE_UPSELL_ENDPOINT = 133724106
private const val ENDPOINT_PARAMS = 1
private const val PARAMS_VIDEO_ID = 4
private const val PARAMS_COLLECTION = 5
private const val COLLECTION_PLAYLIST = 10
private const val PLAYLIST_ID = 2
private const val ALBUM_PLAYLIST_ID = 3

/** The video a song's offline upsell is for, null for a playlist; params are a URL-encoded base64url protobuf. */
@Export
fun videoId(params: String): String? = Proto.string(decode(params), PARAMS_VIDEO_ID)

/** The playlist or album an offline upsell is for, null for a song. */
@Export
fun playlistId(params: String): String? {
    val collection = Proto.bytes(decode(params), PARAMS_COLLECTION) ?: return null
    val playlist = Proto.bytes(collection, COLLECTION_PLAYLIST) ?: return null
    return Proto.string(playlist, PLAYLIST_ID) ?: Proto.string(playlist, ALBUM_PLAYLIST_ID)
}

/** The command a song's Download runs: an offline upsell that names it. */
internal fun offlineUpsell(videoId: String): ByteArray = offlineUpsell(Proto.Writer().string(PARAMS_VIDEO_ID, videoId))

/** The command a playlist's or album's Download runs. */
internal fun playlistOfflineUpsell(playlistId: String): ByteArray {
    val playlist = Proto.Writer().string(PLAYLIST_ID, playlistId)
    return offlineUpsell(Proto.Writer().message(PARAMS_COLLECTION, Proto.Writer().message(COLLECTION_PLAYLIST, playlist)))
}

private fun offlineUpsell(params: Proto.Writer): ByteArray {
    val encoded = Uri.encode(Base64.encodeToString(params.toByteArray(), Base64.URL_SAFE or Base64.NO_WRAP))
    return Proto.Writer()
        .message(OFFLINE_UPSELL_ENDPOINT, Proto.Writer().string(ENDPOINT_PARAMS, encoded))
        .toByteArray()
}

private fun decode(params: String) = Base64.decode(Uri.decode(params), Base64.URL_SAFE)
