// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofVideoStreams")

package app.reseam.youtube.spoof

import android.net.Uri
import app.reseam.bundle.Logger
import app.reseam.runtime.Export
import app.reseam.youtube.core.debug
import app.reseam.youtube.web.WebPlayer
import app.reseam.youtubecommon.settings.YouTubeCommonSettings
import app.reseam.youtubespoof.settings.SpoofSettings
import app.reseam.youtubespoof.settings.SpoofStrings

@Export
fun setClientOrderToUse() {
    val client = clientFromSetting(SpoofSettings.spoofVideoStreamsClient.value)
    StreamingDataRequest.setClientOrder(
        client,
        ClientType.entries,
        true,
        YouTubeCommonSettings.forceOriginalAudio.value,
    )
    if (isSpoofingEnabled() && StreamingDataRequest.usesWebPlayer()) WebPlayer.warmUp()
}

@Export fun isSpoofingEnabled(): Boolean = SpoofSettings.spoofVideoStreams.value

@Export
fun rewriteClientContextOsName(original: String?): String? {
    if (!isSpoofingEnabled()) return original
    val rewritten = StreamingDataRequest.clientOsName
    if (rewritten != null && rewritten != original) {
        Logger.debug { "Client-context OS name spoofed to $rewritten" }
        return rewritten
    }
    return original
}

// Incognito still lists the device's accounts with the signed-in account, so this request does not carry the identity
// the app plays with.
private const val ACCOUNT_LIST_PATH = "/account/accounts_list"

// Downloads retain request identity even when playback spoofing is disabled.
@Export
fun fetchStreams(url: String?, requestHeaders: Map<String?, String?>?, requestBody: ByteArray?) {
    if (url == null) return
    try {
        val uri = Uri.parse(url)
        if (uri.host == "youtubei.googleapis.com" && uri.path?.endsWith(ACCOUNT_LIST_PATH) != true) {
            StreamingDataRequest.setIdentityHeaders(requestHeaders)
        }
        val path = uri.path ?: return
        // Only these carry a player request; player/refresh and the other player/* calls hold other messages.
        if (!path.endsWith("/player") && !path.endsWith("/get_watch")) return
        // Some apps send their offline requests through a path this hook does not see, so downloads use the
        // identity of the latest player request of any kind.
        StreamingDataRequest.setOfflineHeaders(requestHeaders)
        val playerRequest = playerRequest(path, requestBody)
        if (isOfflinePlayerRequest(playerRequest)) return
        val videoId =
            uri.getQueryParameter("id")?.takeIf { it.isNotEmpty() }
                ?: playerRequestVideoId(playerRequest)
                ?: return
        if (isSpoofingEnabled()) StreamingDataRequest.fetchRequest(videoId, requestHeaders, playerRequest)
    } catch (exception: Exception) {
        Logger.error(exception) { "Spoof stream URL failure" }
    }
}

// YouTube can fetch a player response together with the first media, a request the URL hook never sees as a player
// request; the app then waits for the streams while it switches players, and a slow answer loses the switch.
@Export
fun prefetchStreams(videoId: String, isShortAndOpeningOrPlaying: Boolean) {
    if (isSpoofingEnabled()) StreamingDataRequest.prefetch(videoId)
}

@Export
fun getStreamingData(videoId: String?): StreamingData? {
    if (!isSpoofingEnabled() || videoId == null) return null
    val response =
        awaitStreams(videoId)
            ?: run {
                Logger.debug { "Not overriding streaming data (video stream is null): $videoId" }
                return null
            }
    if (response.native) {
        InstalledStreams.installed(videoId, response)
        Logger.debug { "Keeping native streams for $videoId with a server integrity token" }
        return null
    }
    Logger.debug { "Overriding video stream: $videoId" }
    return response
}

@Export
fun getStreamingDataBytes(data: StreamingData, nativeStreamingData: Any?): ByteArray =
    if (data.sabr == null || nativeStreamingData == null) data.response
    else withNativeDetails(data.response, nativeStreamingDataBytes(nativeStreamingData))

@Export external fun nativeStreamingDataBytes(streamingData: Any): ByteArray

@Export
fun onStreamingDataInstalled(videoId: String, data: StreamingData) {
    InstalledStreams.installed(videoId, data)
}

@Export
fun onNativeStreamingDataInstalled(videoId: String?) {
    InstalledStreams.nativeInstalled(videoId)
}

@Export
fun onVideoChanged(videoId: String?) {
    InstalledStreams.videoChanged(videoId)
}

// A signed-in client streams as its own session on the account. The app's heartbeat for the same
// video is a second one, so a plan that allows one device pauses playback.
@Export
fun heartbeatParams(videoId: String?, params: Any?): Any? {
    if (!InstalledStreams.signedIn(videoId)) return params
    Logger.debug { "No heartbeats for $videoId, streamed by a signed-in client" }
    return null
}

@Export
fun removeVideoPlaybackPostBody(uri: Uri?, method: Int, postData: ByteArray?): ByteArray? {
    if (method == 2 && uri != null && issuedDirectUrl(uri)) {
        Logger.debug { "Removed Android video playback POST body for a direct stream URL" }
        return null
    }
    return postData
}

@Export
fun rewriteVideoPlaybackMethod(uri: Uri?, method: Int): Int =
    if (method == 2 && uri != null && issuedDirectUrl(uri)) 1 else method

@Export
fun appendSpoofedClient(original: String?): String? =
    if (
        isSpoofingEnabled() &&
            SpoofSettings.spoofVideoStreamsStatsForNerds.value &&
            !original.isNullOrEmpty()
    ) {
        SpoofStrings.spoofStatsClient(original, InstalledStreams.clientName())
    } else original
