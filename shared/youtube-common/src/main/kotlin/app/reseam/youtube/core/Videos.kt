// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.core

import app.reseam.youtube.captions.VideoCaptions
import org.json.JSONObject

// The server times auto-generated captions by the line for later app versions, and by the word for this one.
private const val CAPTIONS_CLIENT = """{"client":{"clientName":"ANDROID","clientVersion":"20.26.46","androidSdkVersion":34}}"""

// The label for AI comes only as text.
private const val ENGLISH_CLIENT = """{"client":{$WEB,"hl":"en"}}"""
private const val HOW_IT_WAS_MADE =
    "engagementPanels.engagementPanelSectionListRenderer.content.structuredDescriptionContentRenderer.items.howThisWasMadeSectionViewModel.bodyHeader.content"

/** What YouTube says about a single video. */
object Videos {
    fun channelId(videoId: String, result: (String?) -> Unit) =
        InnerTube.lookup(result) { channelIdOf(videoId) }

    /** Blocks until it arrives, and throws when it cannot be asked for. */
    fun channelIdOf(videoId: String): String? =
        InnerTube.request("player", "videoDetails.channelId", JSONObject().put("videoId", videoId)).optJSONObject("videoDetails")?.optString("channelId")?.ifEmpty { null }

    /** Blocks until it arrives. */
    fun title(videoId: String): String? = InnerTube.readOrNull {
        InnerTube.request("player", "videoDetails.title", JSONObject().put("videoId", videoId)).optJSONObject("videoDetails")?.optString("title")?.ifEmpty { null }
    }

    /** When the video was published, as an ISO 8601 time. Blocks until it arrives, and throws when it cannot be asked. */
    fun publishDate(videoId: String): String? =
        InnerTube.request("player", "microformat.playerMicroformatRenderer.publishDate", JSONObject().put("videoId", videoId))
            .optJSONObject("microformat")
            ?.optJSONObject("playerMicroformatRenderer")
            ?.optString("publishDate")
            ?.ifEmpty { null }

    /** Blocks until they arrive, and throws when they cannot be asked for. */
    fun captions(videoId: String): VideoCaptions =
        VideoCaptions.of(InnerTube.request("player", VideoCaptions.FIELDS, JSONObject().put("videoId", videoId), CAPTIONS_CLIENT))

    /** Where to download the video's auto-generated captions with the time of each word. Blocks until it arrives. */
    fun wordCaptionsUrl(videoId: String, language: String): String? = InnerTube.readOrNull {
        captions(videoId).tracks.find { it.isAutomatic && it.language == language }?.url
    }

    /** Whether YouTube labels the video as made with AI, null when it cannot be asked. Blocks until it answers. */
    fun isMadeWithAi(videoId: String): Boolean? = InnerTube.readOrNull {
        "\"Made with AI\"" in InnerTube.request("next", HOW_IT_WAS_MADE, JSONObject().put("videoId", videoId), ENGLISH_CLIENT).toString()
    }
}
