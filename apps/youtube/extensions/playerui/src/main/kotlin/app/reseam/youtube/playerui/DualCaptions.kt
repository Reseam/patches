// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("DualCaptions")

package app.reseam.youtube.playerui

import android.net.Uri
import android.util.Xml
import app.reseam.bundle.Logger
import app.reseam.runtime.Export
import app.reseam.youtube.core.debug
import app.reseam.youtube.settings.PlayerOverlaySettings
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.chromium.net.UrlResponseInfo
import org.xmlpull.v1.XmlPullParser

private const val TIMEDTEXT = "/api/timedtext"
private const val CUE = "p"
private const val WAIT_SECONDS = 5L
private const val TRACKED_REQUESTS = 8

private class Cue(val start: Long, val end: Long, val text: String)

private val downloads = Executors.newCachedThreadPool { Thread(it, "Reseam-DualCaptions").apply { isDaemon = true } }

// Only YouTube's own client may download a translation. Each copy of a track YouTube downloads gets it.
private val secondCues = tracked<CompletableFuture<List<Cue>?>>()
private val translations = tracked<CompletableFuture<List<Cue>?>>()

private fun <T> tracked() =
    object : LinkedHashMap<String, T>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, T>) = size > TRACKED_REQUESTS
    }

@Export external fun download(client: Any, url: String)

@Export
fun request(client: Any, url: String?) {
    val language = captionLanguage(PlayerOverlaySettings.secondCaptionLanguage.value) ?: return
    val uri = url?.let(Uri::parse) ?: return
    if (uri.path != TIMEDTEXT || uri.getQueryParameter("fmt") != "srv3") return
    if (uri.getQueryParameter("tlang") != null || language == uri.getQueryParameter("lang")) return
    // The URL is signed; YouTube's own translations add the language to it as it is.
    val translation = "$url&tlang=$language"
    val cues = CompletableFuture<List<Cue>?>()
    synchronized(secondCues) {
        if (url in secondCues) return
        secondCues[url] = cues
        translations[translation] = cues
    }
    downloads.execute {
        runCatching { download(client, translation) }.onFailure { Logger.error(it) { "Second captions failed" } }
        cues.complete(null)
    }
}

@Export
fun response(info: UrlResponseInfo, body: InputStream): InputStream {
    val (translation, track) = synchronized(secondCues) { translations[info.url] to secondCues[info.url] }
    if (translation != null) {
        val bytes = body.readBytes()
        translation.complete(runCatching { cues(bytes.inputStream()) }.getOrNull())
        return bytes.inputStream()
    }
    val second = track?.let { runCatching { it.get(WAIT_SECONDS, TimeUnit.SECONDS) }.getOrNull() } ?: return body
    Logger.debug { "Second captions: ${second.size}" }
    return merged(body, second).inputStream()
}

private fun cues(stream: InputStream): List<Cue> {
    val parser = Xml.newPullParser().apply { setInput(stream, null) }
    return buildList {
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == CUE) add(parser.readCue())
        }
    }
}

// Auto-generated captions time their words one by one.
private fun XmlPullParser.readCue(): Cue {
    val start = getAttributeValue(null, "t")?.toLongOrNull() ?: 0
    val duration = getAttributeValue(null, "d")?.toLongOrNull() ?: 0
    val text = buildString { while (next() != XmlPullParser.END_TAG || name != CUE) if (eventType == XmlPullParser.TEXT) append(text) }
    return Cue(start, start + duration, text.trim())
}

private fun merged(first: InputStream, second: List<Cue>): ByteArray {
    val parser = Xml.newPullParser().apply { setInput(first, null) }
    val output = ByteArrayOutputStream()
    val serializer = Xml.newSerializer().apply { setOutput(output, Charsets.UTF_8.name()) }
    serializer.startDocument(Charsets.UTF_8.name(), null)
    while (parser.next() != XmlPullParser.END_DOCUMENT) {
        when (parser.eventType) {
            XmlPullParser.START_TAG -> {
                serializer.startTag(null, parser.name)
                (0 until parser.attributeCount).forEach { serializer.attribute(null, parser.getAttributeName(it), parser.getAttributeValue(it)) }
                if (parser.name == CUE) {
                    val cue = parser.readCue()
                    val translation = second.filter { it.start < cue.end && it.end > cue.start }.joinToString(" ") { it.text }
                    serializer.text(if (cue.text.isEmpty() || translation.isEmpty()) cue.text else "${cue.text}\n$translation")
                    serializer.endTag(null, CUE)
                }
            }
            XmlPullParser.END_TAG -> serializer.endTag(null, parser.name)
            XmlPullParser.TEXT -> serializer.text(parser.text)
        }
    }
    serializer.endDocument()
    return output.toByteArray()
}
