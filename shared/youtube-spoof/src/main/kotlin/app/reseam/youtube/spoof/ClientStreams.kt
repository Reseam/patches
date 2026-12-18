// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.spoof

import android.net.Uri
import app.reseam.bundle.Logger
import app.reseam.youtube.core.debug
import app.reseam.youtube.web.WebPlayer
import java.io.IOException
import java.util.Locale
import java.util.UUID

/** Gets one video's streams from one client, with the visitor and attestation that client needs. */
internal class ClientStreams(
    private val videoId: String,
    private val reloadToken: String?,
    private val config: StreamConfiguration,
    private val offline: Boolean,
    private val http: StreamRequestHttp,
) {
    // A cut-off visitor stays cut off, so the client tries freshly issued ones and keeps the one that is served. A client
    // that cuts off every one is passed over for a while, rather than costing each video the same requests. A signed-out
    // request is asked to sign in when the video needs an account or when the server distrusts the visitor; only a fresh
    // visitor tells the two apart, and one issued moments ago is not worth replacing.
    fun streams(client: ClientType, appVisitor: String?, attemptDeadline: Long): StreamingData? {
        var issued = FreshVisitors.of(client)
        var visitor = issued?.id ?: appVisitor
        for (fresh in FRESH_VISITOR_TRIES downTo 0) {
            try {
                return attempt(client, visitor, attemptDeadline).also { served ->
                    if (served != null) issued?.let { FreshVisitors.keep(client, it) }
                }
            } catch (_: StreamsCutOff) {
                Logger.info { "Spoof client $client cuts off its streams for this visitor" }
            } catch (challenge: VisitorChallenged) {
                Logger.info { "Spoof client $client: ${challenge.message}" }
                if (issued?.isRecent == true) return null
            }
            FreshVisitors.forget(client)
            if (fresh == 0) break
            issued = freshVisitor(client, attemptDeadline) ?: return null
            visitor = issued.id
        }
        FreshVisitors.exhaust(client)
        return null
    }

    // The visitor comes back in the response context, which only the full response carries.
    private fun freshVisitor(client: ClientType, attemptDeadline: Long): IssuedVisitor? =
        (if (client.usesWebPlayer) WebPlayer.open(attemptDeadline) else null).use { web ->
            val response = send(client, null, web, attestation(client, web, attemptDeadline), attemptDeadline, true)
            parsePlayerResponse(response).visitorData?.let(::IssuedVisitor)
        }

    private fun attestation(client: ClientType, web: WebPlayer.Session?, attemptDeadline: Long): WebPlayer.Attestation? {
        val attestation =
            when (client) {
                ClientType.WEB -> checkNotNull(web).attest(videoId)
                ClientType.TV, ClientType.SAMSUNG_TV ->
                    WebPlayer.Attestation(
                        TvProfile.get(client.userAgent, remaining(attemptDeadline)),
                        "",
                        Long.MAX_VALUE,
                        UUID.randomUUID().toString(),
                    )
                else -> null
            }
        val locale = localeFor(client)
        attestation?.client?.apply {
            put("hl", locale.language)
            if (locale.country.isNotEmpty()) put("gl", locale.country)
        }
        return attestation
    }

    private fun attempt(
        client: ClientType,
        visitor: String?,
        attemptDeadline: Long,
    ): StreamingData? {
        return (if (client.usesWebPlayer) WebPlayer.open(attemptDeadline) else null).use { web ->
            val attestation = attestation(client, web, attemptDeadline)
            val response = send(client, visitor, web, attestation, attemptDeadline)
            remaining(attemptDeadline)
            val parsed = parsePlayerResponse(response).withoutUnplayableFormats()
            if (parsed.status == PLAYER_STATUS_LOGIN_REQUIRED && !client.requiresAccount) {
                throw VisitorChallenged(parsed.reason)
            }
            val streamingData = parsed.streamingData
            if (parsed.status != PLAYER_STATUS_OK || streamingData == null) {
                Logger.info {
                    "Spoof client $client has no playable response, status ${parsed.status}" +
                        (parsed.reason?.let { ": $it" } ?: "")
                }
                return null
            }
            if (client.sabr) {
                val sabr =
                    resolveSabrData(
                        videoId,
                        client,
                        parsed,
                        checkNotNull(web),
                        checkNotNull(attestation),
                    )
                remaining(attemptDeadline)
                return StreamingData(sabr, if (offline) response else null)
            }
            val resolved = resolveStreams(streamingData, visitor, web)
            val streams = if (config.preferAvc) preferMultipleAvcQualities(resolved) else resolved
            remaining(attemptDeadline)
            if (!hasAdaptiveStreams(streams)) {
                Logger.info { "Spoof client $client has no resolved adaptive audio/video pair" }
                return null
            }
            if (!servesInFull(streams, attemptDeadline)) throw StreamsCutOff()
            Logger.debug { "Built stream response for $videoId using ${client.friendlyName}" }
            return StreamingData(streams, client, if (offline) response else null)
        }
    }

    // For some visitors the server sends only the first part of a direct stream and refuses the rest without an
    // attestation: playback stalls there, and a download would be stored cut short.
    private fun servesInFull(streamingData: ByteArray, attemptDeadline: Long): Boolean {
        val (stream, length) =
            streamUrls(streamingData)
                .map { Uri.parse(it.url) }
                .mapNotNull { uri -> streamLength(uri)?.let { uri to it } }
                .maxByOrNull { (_, length) -> length } ?: return !offline
        return http.servesLastByte(stream, length, attemptDeadline)
    }

    private fun localeFor(client: ClientType): Locale =
        config.locale.takeUnless { client.multiAudioTracks } ?: Locale.getDefault()

    private fun send(
        client: ClientType,
        visitor: String?,
        web: WebPlayer.Session?,
        attestation: WebPlayer.Attestation?,
        attemptDeadline: Long,
        fullResponse: Boolean = client.sabr || offline,
    ): ByteArray {
        val json = innertubeBody(client, videoId, visitor, localeFor(client), web, attestation, reloadToken)
        if (client == ClientType.WEB) {
            val response = checkNotNull(web).player(json, checkNotNull(attestation).client)
            if (response.size > MAX_RESPONSE_BYTES)
                throw IOException("Player response is too large")
            return response
        }
        return http.send(client, json, visitor, attestation, fullResponse, attemptDeadline)
    }
}

private const val FRESH_VISITOR_TRIES = 2

private class StreamsCutOff : IOException("Streams are cut off for this visitor")

private class VisitorChallenged(reason: String?) :
    IOException(listOfNotNull("asked to sign in with this visitor", reason).joinToString(": "))
