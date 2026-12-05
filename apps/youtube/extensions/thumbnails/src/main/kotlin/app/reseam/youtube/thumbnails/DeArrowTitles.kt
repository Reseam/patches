// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.thumbnails

import app.reseam.bundle.Logger
import app.reseam.bundle.openHttp
import app.reseam.runtime.Export
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.core.readResponseText
import app.reseam.youtube.litho.Filter
import app.reseam.youtube.litho.VideoLockup
import app.reseam.youtube.litho.valueOrRenderLater
import app.reseam.youtube.settings.AppearanceSettings
import java.security.MessageDigest
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import org.json.JSONObject

// The branding of every video whose ID hash starts the same, so the server does not learn which one is wanted.
private const val BRANDING_URL = "https://sponsor.ajay.app/api/branding/"
private const val HASH_PREFIX_LENGTH = 4

private const val CACHED_VIDEOS = 300

private val fetches = Executors.newFixedThreadPool(4) { Thread(it, "Reseam-DeArrow").apply { isDaemon = true } }
private val titles =
    object : LinkedHashMap<String, CompletableFuture<String?>>(CACHED_VIDEOS, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CompletableFuture<String?>>) = size > CACHED_VIDEOS
    }

@Export
class DeArrowTitlesFilter : Filter() {
    init {
        addTreeRewrite(VideoLockup.TREE, ::withDeArrowTitle)
    }
}

private fun withDeArrowTitle(tree: ByteArray): ByteArray {
    if (!AppearanceSettings.dearrowTitles.value) return tree
    val card = VideoLockup.of(tree) ?: return tree
    val original = card.title ?: return tree
    val title = title(card.videoId) ?: return tree
    return ProtoTree.replaceStrings(tree, mapOf(original to title))
}

private fun title(videoId: String): String? =
    synchronized(titles) {
        titles.getOrPut(videoId) {
            CompletableFuture.supplyAsync({ fetchTitle(videoId) }, fetches).exceptionally {
                Logger.error(it) { "DeArrow title fetch failed for $videoId" }
                null
            }
        }
    }.valueOrRenderLater()

// Titles come best first; one counts once locked or not voted down, and marks the original title as best.
private fun fetchTitle(videoId: String): String? {
    val hash = MessageDigest.getInstance("SHA-256").digest(videoId.toByteArray()).joinToString("") { "%02x".format(it) }
    val body =
        openHttp(BRANDING_URL + hash.take(HASH_PREFIX_LENGTH)) {
            setRequestProperty("User-Agent", "Reseam/YouTube")
            if (responseCode == 200) readResponseText(4_194_304, "DeArrow response is too large") else null
        } ?: return null
    val best = JSONObject(body).optJSONObject(videoId)?.optJSONArray("titles")?.optJSONObject(0) ?: return null
    val trusted = best.optBoolean("locked") || best.optInt("votes") >= 0
    // A > before a word keeps DeArrow's auto-formatting off that word; without the formatter it is dropped.
    return best.getString("title").replace(">", "").takeIf { trusted && !best.optBoolean("original") }
}
