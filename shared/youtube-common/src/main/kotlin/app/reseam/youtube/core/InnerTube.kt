// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.core

import app.reseam.bundle.Logger
import app.reseam.bundle.openHttp
import app.reseam.bundle.postToMainThread
import app.reseam.bundle.send
import java.io.IOException
import java.net.HttpURLConnection
import java.util.concurrent.Executors
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener

private const val API = "https://youtubei.googleapis.com/youtubei/v1"
private const val TIMEOUT_MILLISECONDS = 5_000

// The app's own client needs its attestation to browse; any WEB release answers public lookups,
// and old ones keep working for years.
private const val WEB = """"clientName":"WEB","clientVersion":"2.20250101.00.00""""
private const val CLIENT = """{"client":{$WEB}}"""

// The server times auto-generated captions by the line for later app versions, and by the word for this one.
private const val WORD_CAPTIONS_CLIENT = """{"client":{"clientName":"ANDROID","clientVersion":"20.26.46","androidSdkVersion":34}}"""
private const val CAPTION_TRACKS = "captions.playerCaptionsTracklistRenderer.captionTracks"

// The label for AI comes only as text.
private const val ENGLISH_CLIENT = """{"client":{$WEB,"hl":"en"}}"""
private const val HOW_IT_WAS_MADE =
    "engagementPanels.engagementPanelSectionListRenderer.content.structuredDescriptionContentRenderer.items.howThisWasMadeSectionViewModel.bodyHeader.content"

private const val MUSIC_CLIENT = """{"client":{"clientName":"ANDROID_MUSIC","clientVersion":"9.51.51"}}"""
private const val LYRIC_LINES =
    "content.engagementPanelSectionListRenderer.content.elementRenderer.newElement.type.componentType.model.timedLyricsModel.lyricsData.timedLyricsData.lyricLine"
private val LYRIC_LINE = Regex(""""lyricLine":("(?:[^"\\]|\\.)*")""")

private const val PLAYLIST_ITEMS =
    "contents.twoColumnBrowseResultsRenderer.tabs.tabRenderer.content.sectionListRenderer.contents.itemSectionRenderer.contents"
private val CONTENT_ID = Regex(""""contentId":"([^"]+)"""")

/** Ends the name of the channels YouTube makes for artists, whose videos are songs that show their cover the whole time. */
const val SONG_CHANNEL = " - Topic"

/** Public data the app does not hand to patches. Null on failure; callbacks run on the main thread. */
object InnerTube {
    private val executor = Executors.newSingleThreadExecutor()

    fun channelId(videoId: String, result: (String?) -> Unit) =
        lookup(result) {
            request("player", "videoDetails.channelId", JSONObject().put("videoId", videoId))
                .optJSONObject("videoDetails")
                ?.optString("channelId")
        }

    /** Blocks until it arrives. */
    fun title(videoId: String): String? = readOrNull {
        request("player", "videoDetails.title", JSONObject().put("videoId", videoId)).optJSONObject("videoDetails")?.optString("title")?.ifEmpty { null }
    }

    class Song(val title: String, val artist: String, val seconds: Long)

    /** Blocks until it arrives. */
    fun song(videoId: String): Song? = readOrNull {
        request("player", "videoDetails(title,author,lengthSeconds)", JSONObject().put("videoId", videoId)).optJSONObject("videoDetails")?.let {
            Song(it.getString("title"), it.getString("author").removeSuffix(SONG_CHANNEL), it.getString("lengthSeconds").toLong())
        }
    }

    /** When the video was published, as an ISO 8601 time. Blocks until it arrives, and throws when it cannot be asked. */
    fun publishDate(videoId: String): String? =
        request("player", "microformat.playerMicroformatRenderer.publishDate", JSONObject().put("videoId", videoId))
            .optJSONObject("microformat")
            ?.optJSONObject("playerMicroformatRenderer")
            ?.optString("publishDate")
            ?.ifEmpty { null }

    /** Where to download the video's auto-generated captions with the time of each word. Blocks until it arrives. */
    fun wordCaptionsUrl(videoId: String, language: String): String? = readOrNull {
        request("player", CAPTION_TRACKS, JSONObject().put("videoId", videoId), WORD_CAPTIONS_CLIENT)
            .optJSONObject("captions")
            ?.optJSONObject("playerCaptionsTracklistRenderer")
            ?.optJSONArray("captionTracks")
            ?.let { tracks -> (0 until tracks.length()).map(tracks::getJSONObject) }
            ?.find { it.optString("kind") == "asr" && it.getString("languageCode") == language }
            ?.getString("baseUrl")
    }

    /** The channel's handle with its @. */
    fun channelHandle(channelId: String, result: (String?) -> Unit) =
        lookup(result) {
            request(
                    "browse",
                    "metadata.channelMetadataRenderer.vanityChannelUrl",
                    JSONObject().put("browseId", channelId),
                )
                .optJSONObject("metadata")
                ?.optJSONObject("channelMetadataRenderer")
                ?.optString("vanityChannelUrl")
                ?.substringAfterLast('/')
                ?.takeIf { it.startsWith("@") }
        }

    /** Whether YouTube labels the video as made with AI, null when it cannot be asked. Blocks until it answers. */
    fun isMadeWithAi(videoId: String): Boolean? = readOrNull {
        "\"Made with AI\"" in request("next", HOW_IT_WAS_MADE, JSONObject().put("videoId", videoId), ENGLISH_CLIENT).toString()
    }

    /** The lines of YouTube Music's lyrics panel [panel] with [params]. Blocks until they arrive. */
    fun lyricLines(panel: String, params: String): List<String>? = readOrNull {
        val answer = request("get_panel", LYRIC_LINES, JSONObject().put("panelId", panel).put("params", params), MUSIC_CLIENT)
        LYRIC_LINE.findAll(answer.toString()).map { JSONTokener(it.groupValues[1]).nextValue() as String }.toList().ifEmpty { null }
    }

    /** The first page of a playlist's videos, in order. Blocks until they arrive. */
    fun playlistVideoIds(playlistId: String): List<String>? = readOrNull {
        val page = request("browse", "$PLAYLIST_ITEMS.lockupViewModel.contentId", JSONObject().put("browseId", "VL$playlistId"))
        CONTENT_ID.findAll(page.toString()).map { it.groupValues[1] }.toList().ifEmpty { null }
    }

    private fun lookup(result: (String?) -> Unit, read: () -> String?) {
        executor.execute {
            val value = readOrNull(read)?.ifEmpty { null }
            postToMainThread { result(value) }
        }
    }

    private fun <T> readOrNull(read: () -> T?): T? =
        try {
            read()
        } catch (e: IOException) {
            Logger.warn(e) { "InnerTube lookup failed" }
            null
        } catch (e: JSONException) {
            Logger.warn(e) { "InnerTube lookup returned unreadable JSON" }
            null
        }

    private fun request(endpoint: String, fields: String, body: JSONObject, client: String = CLIENT): JSONObject =
        openHttp("$API/$endpoint?prettyPrint=false&fields=$fields") {
            requestMethod = "POST"
            connectTimeout = TIMEOUT_MILLISECONDS
            readTimeout = TIMEOUT_MILLISECONDS
            setRequestProperty("Content-Type", "application/json")
            send(body.put("context", JSONObject(client)).toString().toByteArray())
            if (responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP $responseCode")
            JSONObject(inputStream.bufferedReader().use { it.readText() })
        }
}
