// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("WordCaptions")

package app.reseam.youtube.playerui

import android.net.Uri
import app.reseam.bundle.Logger
import app.reseam.bundle.openHttp
import app.reseam.runtime.Export
import app.reseam.youtube.core.InnerTube
import app.reseam.youtube.core.debug
import app.reseam.youtube.settings.PlayerOverlaySettings
import java.io.InputStream
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import org.chromium.net.UrlResponseInfo

private const val TIMED_BY_LINE = "xpo"
private const val TIMEOUT_MILLISECONDS = 5_000

private val wordTracks = tracked<CompletableFuture<ByteArray?>>()

@Export
fun fetchWords(url: String?) {
    val uri = url?.let(Uri::parse) ?: return
    val timedByLine = uri.path == TIMEDTEXT && uri.getQueryParameter("kind") == "asr" && uri.getQueryParameter("exp") == TIMED_BY_LINE
    if (!timedByLine || uri.getQueryParameter("tlang") != null || uri.getQueryParameter("fmt") != "srv3") return
    // Second captions are added to whole lines.
    if (captionLanguage(PlayerOverlaySettings.secondCaptionLanguage.value) != null) return
    val videoId = uri.getQueryParameter("v") ?: return
    val language = uri.getQueryParameter("lang") ?: return
    synchronized(wordTracks) {
        wordTracks.getOrPut(url) { CompletableFuture.supplyAsync { wordTrack(videoId, language) } }
    }
}

@Export
fun withWords(info: UrlResponseInfo, body: InputStream): InputStream {
    val track = synchronized(wordTracks) { wordTracks[info.url] } ?: return body
    val words =
        runCatching { track.get(WAIT_SECONDS, TimeUnit.SECONDS) }
            .onFailure { Logger.error(it) { "Word-by-word captions failed" } }
            .getOrNull() ?: return body
    Logger.debug { "Word-by-word captions" }
    body.close()
    return words.inputStream()
}

private fun wordTrack(videoId: String, language: String): ByteArray? =
    InnerTube.wordCaptionsUrl(videoId, language)?.let { url ->
        openHttp("$url&fmt=srv3") {
            connectTimeout = TIMEOUT_MILLISECONDS
            readTimeout = TIMEOUT_MILLISECONDS
            inputStream.readBytes().takeIf { it.isNotEmpty() }
        }
    }
