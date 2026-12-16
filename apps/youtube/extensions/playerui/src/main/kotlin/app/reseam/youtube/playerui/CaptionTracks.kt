// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("CaptionSelection")

package app.reseam.youtube.playerui

import app.reseam.runtime.Export
import java.lang.ref.WeakReference

/** Implemented on the app's caption tracks by the patch. */
@Export
interface CaptionTrack {
    @Export fun patch_getLanguageCode(): String?

    /** "." starts an uploaded track, "a." an auto-generated one and "t" a translation. */
    @Export fun patch_getVssId(): String?

    @Export fun patch_getVideoId(): String?

    @Export fun patch_getUrl(): String?

    /** A translation of this track, built as YouTube builds the ones it offers. */
    @Export fun patch_translate(language: String, vssId: String, url: String, name: String): CaptionTrack
}

/** Implemented on the current video's caption tracks by the patch. */
@Export
interface CaptionTracks {
    /** The tracks of the playing audio track, as the captions menu lists them. */
    @Export fun patch_getTracks(): List<*>?
}

@Volatile private var videoTracks = WeakReference<CaptionTracks>(null)
@Volatile private var shownTrack = WeakReference<CaptionTrack>(null)

/** Whether captions show: the off entry and the auto-translate entry have no vssId of a real track. */
internal val CaptionTrack.isReal: Boolean
    get() = patch_getVssId().orEmpty().let { it.startsWith(".") || it.startsWith("a.") || it.startsWith("t") }

internal fun CaptionTracks.uploaded(): List<CaptionTrack> = startingWith(".")

internal fun CaptionTracks.generated(): List<CaptionTrack> = startingWith("a.")

private fun CaptionTracks.startingWith(prefix: String) =
    patch_getTracks().orEmpty().filterIsInstance<CaptionTrack>().filter { it.patch_getVssId()?.startsWith(prefix) == true }

@Export
fun trackSelected(tracks: CaptionTracks?, track: CaptionTrack?, reason: String?): CaptionTrack? =
    selectTrack(tracks, track, reason).also {
        videoTracks = WeakReference(tracks)
        shownTrack = WeakReference(it)
    }

/** The captions the video shows, or its own captions while they are off. Null for a video without any. */
internal fun currentTrack(videoId: String): CaptionTrack? {
    val tracks = videoTracks.get() ?: return null
    return (listOfNotNull(shownTrack.get()?.takeIf { it.isReal }) + tracks.uploaded() + tracks.generated())
        .firstOrNull { it.patch_getVideoId() == videoId }
}
