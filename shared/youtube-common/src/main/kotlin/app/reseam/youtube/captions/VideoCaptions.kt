// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.captions

import app.reseam.bundle.objects
import org.json.JSONObject

/** The captions of a video, as its player response lists them. */
class VideoCaptions(
    val title: String,
    val author: String,
    val channelId: String,
    val tracks: List<Track>,
    private val audioTracks: List<AudioTrack>,
) {
    class Track(val url: String, val language: String, val isAutomatic: Boolean)

    /** [id] is a language and a number, as `en-US.4`. [captions] is the place of its captions among [tracks]. */
    class AudioTrack(val id: String, val captions: Int)

    /** The captions of what the video was made with, not of a dub or in translation: automatic ones over the uploader's. */
    val spoken: Track?
        get() {
            val original = audioTracks.find { it.id.endsWith(ORIGINAL) }
            if (original == null) return tracks.find { it.isAutomatic } ?: audioTracks.singleOrNull()?.let { tracks.getOrNull(it.captions) }
            val inItsLanguage = tracks.filter { languageOf(it.language) == languageOf(original.id) }
            return inItsLanguage.find { it.isAutomatic } ?: inItsLanguage.firstOrNull()
        }

    companion object {
        const val FIELDS =
            "videoDetails(title,author,channelId)," +
                "captions.playerCaptionsTracklistRenderer(captionTracks(baseUrl,languageCode,kind),audioTracks(audioTrackId,defaultCaptionTrackIndex))"

        private const val ORIGINAL = ".4"

        fun of(player: JSONObject): VideoCaptions {
            val details = player.getJSONObject("videoDetails")
            val captions = player.optJSONObject("captions")?.optJSONObject("playerCaptionsTracklistRenderer")
            return VideoCaptions(
                title = details.getString("title"),
                author = details.getString("author"),
                channelId = details.getString("channelId"),
                tracks = captions?.optJSONArray("captionTracks")?.objects().orEmpty()
                    .map { Track(it.getString("baseUrl"), it.getString("languageCode"), it.optString("kind") == "asr") },
                audioTracks = captions?.optJSONArray("audioTracks")?.objects().orEmpty()
                    .map { AudioTrack(it.optString("audioTrackId"), it.optInt("defaultCaptionTrackIndex", -1)) },
            )
        }

        private fun languageOf(id: String): String = id.substringBefore('.').substringBefore('-')
    }
}
