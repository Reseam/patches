// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Dislikes")

package app.reseam.youtubemusic.dislikes

import android.util.LruCache
import app.reseam.bundle.Logger
import app.reseam.bundle.isMainThread
import app.reseam.bundle.openHttp
import app.reseam.runtime.Export
import app.reseam.youtube.core.formatCount
import app.reseam.youtube.core.formatPercentage
import app.reseam.youtubemusic.queue.ActionBar
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import java.io.IOException
import org.json.JSONException
import org.json.JSONObject

private const val API = "https://returnyoutubedislikeapi.com/votes?videoId="
private const val TIMEOUT_MILLISECONDS = 1_500
private const val REMEMBERED_SONGS = 100

private val votes = LruCache<String, Votes>(REMEMBERED_SONGS)

private class Votes(val likes: Long, val dislikes: Long)

@Export fun isEnabled(): Boolean = YouTubeMusicSettings.showDislikes.value != "off"

/** The [response] with the number of dislikes beside the likes, null when it cannot be known. */
@Export
fun withDislikes(response: ByteArray): ByteArray? {
    if (isMainThread()) return null
    val videoId = ActionBar.videoId(response) ?: return null
    val votes = votes.get(videoId) ?: fetch(videoId)?.also { votes.put(videoId, it) } ?: return null
    return ActionBar.withDislikes(response, label(votes))
}

private fun label(votes: Votes): String =
    if (YouTubeMusicSettings.showDislikes.value == "percentage")
        formatPercentage(votes.dislikes.toFloat() / (votes.likes + votes.dislikes).coerceAtLeast(1))
    else formatCount(votes.dislikes)

private fun fetch(videoId: String): Votes? =
    try {
        openHttp(API + videoId) {
            connectTimeout = TIMEOUT_MILLISECONDS
            readTimeout = TIMEOUT_MILLISECONDS
            JSONObject(inputStream.bufferedReader().use { it.readText() }).let { Votes(it.getLong("likes"), it.getLong("dislikes")) }
        }
    } catch (e: IOException) {
        Logger.warn(e) { "Could not load dislikes" }
        null
    } catch (e: JSONException) {
        Logger.warn(e) { "Could not read dislikes" }
        null
    }
