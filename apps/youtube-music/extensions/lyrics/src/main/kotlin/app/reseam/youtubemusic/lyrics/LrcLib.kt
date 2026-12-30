// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtubemusic.lyrics

import android.net.Uri
import app.reseam.bundle.Logger
import app.reseam.bundle.openHttp
import app.reseam.youtube.core.MusicCatalog
import java.io.IOException
import java.net.HttpURLConnection
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private const val API = "https://lrclib.net/api/"
private const val TIMEOUT_MILLISECONDS = 15_000
// Sped up and slowed versions of a song differ in length, and their lyrics in timing.
private const val LENGTH_TOLERANCE_SECONDS = 2
// Uploads of a song add remarks to its title, such as (Lyrics), and their channel is no artist.
private val REMARK = Regex("""[(\[][^)\]]*[)\]]""")

private val requests = Executors.newCachedThreadPool()

/** Blocks until LRCLIB answers; null when it has no lyrics for the song or cannot be asked. */
internal fun findLyrics(videoId: String): List<Line>? {
    val song = MusicCatalog.song(videoId) ?: return null
    val answers = listOf(
        { exact(song) },
        { search(song, "${song.artist} ${song.title}") },
        { search(song, song.title.replace(REMARK, " ")) },
    ).map { find -> requests.submit(Callable { found(song, find) }) }
    return answers.firstNotNullOfOrNull { it.get() }
}

private fun found(song: MusicCatalog.Song, find: () -> JSONObject?): List<Line>? =
    try {
        find()?.let { lines(it, song) }
    } catch (e: IOException) {
        Logger.warn(e) { "Could not load lyrics" }
        null
    } catch (e: JSONException) {
        Logger.warn(e) { "Could not read lyrics" }
        null
    }

private fun exact(song: MusicCatalog.Song): JSONObject? =
    get("get", "artist_name" to song.artist, "track_name" to song.title, "duration" to "${song.seconds}")?.let(::JSONObject)

private fun search(song: MusicCatalog.Song, query: String): JSONObject? {
    val results = JSONArray(get("search", "q" to query) ?: return null)
    return (0 until results.length()).map(results::getJSONObject)
        .filter { abs(it.optDouble("duration") - song.seconds) <= LENGTH_TOLERANCE_SECONDS }
        .maxByOrNull { if (it.isNull("syncedLyrics")) 0 else 1 }
}

private fun lines(result: JSONObject, song: MusicCatalog.Song): List<Line>? =
    when {
        !result.isNull("syncedLyrics") -> timedLines(result.getString("syncedLyrics"), song.seconds * 1000)
        !result.isNull("plainLyrics") -> plainLines(result.getString("plainLyrics"))
        else -> null
    }?.ifEmpty { null }

private fun get(endpoint: String, vararg query: Pair<String, String>): String? {
    val url = query.fold(Uri.parse(API + endpoint).buildUpon()) { uri, (name, value) -> uri.appendQueryParameter(name, value) }
    return openHttp(url.build().toString()) {
        connectTimeout = TIMEOUT_MILLISECONDS
        readTimeout = TIMEOUT_MILLISECONDS
        when (responseCode) {
            HttpURLConnection.HTTP_OK -> inputStream.bufferedReader().use { it.readText() }
            HttpURLConnection.HTTP_NOT_FOUND -> null
            else -> throw IOException("HTTP $responseCode")
        }
    }
}
