// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

@file:JvmName("ForceOriginalAudio")

package app.reseam.youtube.audio

import app.reseam.bundle.Logger
import app.reseam.bundle.postToMainThread
import app.reseam.runtime.Export
import app.reseam.youtube.core.debug
import app.reseam.youtubecommon.settings.YouTubeCommonSettings

private const val ORIGINAL_TRACK_SUFFIX = ".4"

/** Implemented on the app's audio track records by the patch. */
@Export
interface AudioTrack {
    @Export fun patch_getId(): String?
}

/** Implemented on the app's stream formats by the patch. */
@Export
interface AudioFormat {
    @Export fun patch_getAudioTrackId(): String?
}

/** Implemented on the app-wide player by the patch; sets its preferred audio track. */
@Export
interface AudioTrackSelector {
    @Export fun patch_selectAudioTrack(id: String)
}

/** A dub chosen in the audio menu, kept for videos with the same [tracks]. */
private class Pick(val id: String, val tracks: Set<String>)

@Volatile private var enabled = false
@Volatile private var player: AudioTrackSelector? = null
@Volatile private var tracks: Set<String> = emptySet()
@Volatile private var pick: Pick? = null
@Volatile private var unanswered: String? = null

@Export
fun setEnabled() {
    enabled = YouTubeCommonSettings.forceOriginalAudio.value
    Logger.debug { "Force original audio: $enabled" }
}

/** While enabled, only the original track (id suffix ".4") is default. */
@Export
fun isDefaultAudioStream(
    original: Boolean,
    audioTrackId: String?,
    audioTrackDisplayName: String?,
): Boolean {
    // Older targets list empty placeholder tracks before the real ones.
    if (!enabled || audioTrackId.isNullOrEmpty()) return original
    return audioTrackId.isOriginal
}

@Export
fun setPlayer(selector: AudioTrackSelector) {
    player = selector
}

/**
 * The track the player asks for from its first request on, or null to leave its preference. The server
 * ignores the default flag and streams the track it picks for the account's or the client's language.
 */
@Export
fun trackToLoad(formats: List<*>): String? {
    if (!enabled) return null
    tracks = formats.mapNotNullTo(mutableSetOf()) { (it as AudioFormat).patch_getAudioTrackId()?.ifEmpty { null } }
    unanswered = null
    return wantedTrack()?.also { Logger.debug { "Loading with audio track $it" } }
}

@Export
fun trackSelected(id: String) {
    pick = if (id.isOriginal) null else Pick(id, tracks)
}

/** Switches back when a video starts on, or the server moves to, another track. */
@Export
fun formatChanged(records: Array<out AudioTrack?>?, currentId: String?) {
    val selector = player
    if (!enabled || selector == null || records == null || currentId == null) return
    tracks = records.mapNotNullTo(mutableSetOf()) { it?.patch_getId() }
    val wanted = wantedTrack() ?: return
    if (wanted == currentId) {
        unanswered = null
        return
    }
    // A server that does not send the track would be asked again with every event.
    if (wanted == unanswered) return
    unanswered = wanted
    Logger.debug { "Selecting audio track $wanted over $currentId" }
    postToMainThread { selector.patch_selectAudioTrack(wanted) }
}

private fun wantedTrack(): String? =
    pick?.takeIf { it.tracks == tracks }?.id ?: tracks.firstOrNull { it.isOriginal }

private val String.isOriginal: Boolean
    get() = endsWith(ORIGINAL_TRACK_SUFFIX)
