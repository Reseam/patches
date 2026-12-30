// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Lyrics")

package app.reseam.youtubemusic.lyrics

import android.util.LruCache
import app.reseam.bundle.appString
import app.reseam.bundle.isMainThread
import app.reseam.runtime.Export
import app.reseam.youtube.core.MusicCatalog
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtubemusic.queue.ActionBar
import app.reseam.youtubemusic.settings.LyricsSettings
import java.util.WeakHashMap
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

private const val REMEMBERED_SONGS = 50
private const val WAIT_SECONDS = 15L

private val lookups = Executors.newCachedThreadPool()
private val lyrics = LruCache<String, Future<List<Line>?>>(REMEMBERED_SONGS)
private val panelRequests = WeakHashMap<Any, MutableList<String>>()

// An open panel asks for a song without lyrics by its own parameters. These are ours for the same song.
private val ownPanels = LruCache<String, String>(REMEMBERED_SONGS)
// The song of the panel the app asked for last, null when its button is not one of ours.
@Volatile private var requestedSong: String? = null

/** The [response] with a lyrics button that works, null when YouTube Music has lyrics for the song itself. */
@Export
fun withButton(response: ByteArray): ByteArray? {
    val videoId = ActionBar.videoId(response) ?: return null
    val params = LyricsPanel.params(videoId)
    val enabled = ActionBar.withLyrics(response, params) ?: return null
    ActionBar.lyricsUpdateParams(response)?.let { ownPanels.put(it, params) }
    lookUp(videoId)
    return enabled
}

/** The [value] to set on a panel [request], which gets the panel's name first and then its parameters. */
@Export
fun panelRequestValue(request: Any, value: String?): String? {
    if (value == null) return null
    val sent = ownPanels.get(value) ?: value
    synchronized(panelRequests) { panelRequests.getOrPut(request, ::mutableListOf) += sent }
    return sent
}

/**
 * Gets what a lyrics panel will show before its [request] goes out. The app reads the answer on the main thread, which
 * cannot wait for LRCLIB or a translation.
 */
@Export
fun beforePanelRequest(request: Any) {
    val values = synchronized(panelRequests) { panelRequests.remove(request) } ?: return
    if (values.firstOrNull() != ActionBar.LYRICS_PANEL) return
    requestedSong = values.getOrNull(1)?.let(LyricsPanel::song)
    if (isMainThread()) return
    val found = foundLyrics()
    if (!Readings.isEnabled) return
    val lines = found?.map(Line::text) ?: values.getOrNull(1)?.let { MusicCatalog.lyricLines(ActionBar.LYRICS_PANEL, it) }
    lines?.let(Readings::prepare)
}

@Export
fun changesPanels(): Boolean = LyricsSettings.lyricsFromLrcLib.value || Readings.isEnabled

/** The [panel] with LRCLIB's lyrics and with readings, as set; null when it is no lyrics panel or needs neither. */
@Export
fun changed(panel: ByteArray): ByteArray? {
    val found = if (LyricsSettings.lyricsFromLrcLib.value) withFoundLyrics(panel) else null
    val current = found ?: panel
    val lines = LyricsPanel.texts(current)
    if (lines.isEmpty() || !Readings.isEnabled) return found
    val read = LyricsPanel.withTexts(current, lines.map(Readings::below))
    return if (lines.any(Readings::isTranslated)) LyricsPanel.withoutTranslation(read) else read
}

/** Null when the panel was not opened by a button from [withButton]. */
private fun withFoundLyrics(panel: ByteArray): ByteArray? {
    if (requestedSong == null || !LyricsPanel.isTemplate(panel)) return null
    val lines = foundLyrics() ?: return LyricsPanel.withLines(panel, listOf(Line(notAvailable(), null, null)), null)
    return LyricsPanel.withLines(panel, lines, "LRCLIB")
}

private fun foundLyrics(): List<Line>? = requestedSong?.let { await(lookUp(it)) }

private fun lookUp(videoId: String): Future<List<Line>?> =
    synchronized(lyrics) {
        lyrics.get(videoId) ?: lookups.submit(Callable { findLyrics(videoId) }).also { lyrics.put(videoId, it) }
    }

private fun await(lookup: Future<List<Line>?>): List<Line>? =
    try {
        lookup.get(if (isMainThread()) 0 else WAIT_SECONDS, TimeUnit.SECONDS)
    } catch (_: TimeoutException) {
        null
    }

private fun notAvailable() = YouTubeContext.applicationContext.appString("lyrics_not_available_at_this_time")
