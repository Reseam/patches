// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.twitch.embeddedads

import android.net.Uri
import app.reseam.bundle.openHttp
import app.reseam.bundle.send
import app.reseam.twitch.settings.AdsSettings
import java.io.IOException
import java.net.HttpURLConnection
import java.util.UUID
import org.json.JSONException
import org.json.JSONObject

private const val GQL_URL = "https://gql.twitch.tv/gql"
private const val TOKEN_QUERY =
    $$"query($login: String!, $params: PlaybackAccessTokenParams!) { streamPlaybackAccessToken(channelName: $login, params: $params) { value signature authorization { isForbidden } } }"
private const val RECORDING_QUERY =
    $$"query($login: String!) { user(login: $login) { videos(first: 1, type: ARCHIVE, sort: TIME) { edges { node { id status } } } } }"
private const val RECORDING_TOKEN_QUERY =
    $$"query($id: ID!, $params: PlaybackAccessTokenParams!) { videoPlaybackAccessToken(id: $id, params: $params) { value signature } }"
private const val TIMEOUT_MILLIS = 1_500

// A token asked for without a device ID can start on a "commercial break in progress" slate.
private val deviceId = UUID.randomUUID().toString().replace("-", "")

internal class Token(val value: String, val signature: String)

internal fun fetchToken(channel: String, platform: String, playerType: String, deadline: Long): Token? {
    val token = query(TOKEN_QUERY, JSONObject().put("login", channel).put("params", tokenParams(platform, playerType)), deadline)
        ?.optJSONObject("streamPlaybackAccessToken") ?: return null
    // Usher refuses a forbidden token, such as one for a sub-only or geoblocked stream, so its playlist would only use up search time.
    val forbidden = token.optJSONObject("authorization")?.optBoolean("isForbidden") == true
    return if (forbidden) null else tokenOf(token)
}

/** The ID of the video Twitch is recording of [channel]'s broadcast, or null when the channel keeps none. */
internal fun fetchRecordingId(channel: String, deadline: Long): String? {
    val video = query(RECORDING_QUERY, JSONObject().put("login", channel), deadline)
        ?.optJSONObject("user")?.optJSONObject("videos")?.optJSONArray("edges")?.optJSONObject(0)?.optJSONObject("node")
    return if (video?.optString("status") == "RECORDING") video.optString("id") else null
}

internal fun fetchRecordingToken(videoId: String, deadline: Long): Token? =
    query(RECORDING_TOKEN_QUERY, JSONObject().put("id", videoId).put("params", tokenParams("web", "site")), deadline)
        ?.optJSONObject("videoPlaybackAccessToken")?.let(::tokenOf)

private fun tokenParams(platform: String, playerType: String): JSONObject =
    JSONObject().put("platform", platform).put("playerBackend", "mediaplayer").put("playerType", playerType)

private fun tokenOf(token: JSONObject): Token? {
    val value = token.optString("value")
    val signature = token.optString("signature")
    return if (value.isEmpty() || signature.isEmpty()) null else Token(value, signature)
}

/** The data Twitch answers [query] with before [deadline], or null. */
private fun query(query: String, variables: JSONObject, deadline: Long): JSONObject? {
    val request = JSONObject().put("query", query).put("variables", variables)
    val response = fetchText(GQL_URL, deadline) {
        requestMethod = "POST"
        setRequestProperty("Client-ID", AdsSettings.swapEmbeddedAdsClientId.value)
        setRequestProperty("X-Device-Id", deviceId)
        setRequestProperty("Content-Type", "application/json")
        send(request.toString().toByteArray(Charsets.UTF_8))
    } ?: return null
    return try {
        JSONObject(response).optJSONObject("data")
    } catch (_: JSONException) {
        null
    }
}

/** [usherUrl] with [token] in place of the token it carries. */
internal fun usherUrlWith(usherUrl: String, token: Token): String = withToken(Uri.parse(usherUrl), token).build().toString()

/** The playlist of the video [videoId], asked for like the live playlist at [usherUrl]. */
internal fun recordingUrl(usherUrl: String, videoId: String, token: Token): String =
    withToken(Uri.parse(usherUrl), token).path("/vod/$videoId.m3u8").build().toString()

private fun withToken(original: Uri, token: Token): Uri.Builder {
    val builder = original.buildUpon().clearQuery()
    for (name in original.queryParameterNames) {
        if (name == "token" || name == "sig") continue
        original.getQueryParameters(name).forEach { builder.appendQueryParameter(name, it) }
    }
    return builder.appendQueryParameter("token", token.value).appendQueryParameter("sig", token.signature)
}

/** The body of a successful request to [url] that ends before [deadline], or null. */
internal fun fetchText(url: String, deadline: Long, prepare: HttpURLConnection.() -> Unit = {}): String? {
    // Half the time left each for connecting and reading keeps the request within the deadline.
    val timeout = ((deadline - System.currentTimeMillis()) / 2).coerceAtMost(TIMEOUT_MILLIS.toLong()).toInt()
    if (timeout <= 0) return null
    return try {
        openHttp(url) {
            connectTimeout = timeout
            readTimeout = timeout
            prepare()
            if (responseCode == HttpURLConnection.HTTP_OK) inputStream.bufferedReader().use { it.readText() } else null
        }
    } catch (_: IOException) {
        null
    }
}
