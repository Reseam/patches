// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.pangram

import app.reseam.ailabels.Login
import app.reseam.ailabels.Post
import app.reseam.ailabels.checksVideosAutomatically
import app.reseam.ailabels.firstWords
import app.reseam.ailabels.transcriptWordLimit
import kotlin.math.ceil
import org.json.JSONObject

/**
 * Pangram's feed checks do not cover videos, so a transcript takes credits. A verdict of its first words is shared under
 * the largest of [SIZES] within their number, so that people with different limits find each other's.
 */
internal object TranscriptChecks : PangramTextChecks(CreditLogin, page = "history", parallel = 1) {
    private val SIZES = listOf(10_000, 5_000, 2_000, 1_000, 500, 200, 50)
    private const val ENOUGH_WORDS = 1_000
    private const val WORDS_PER_CREDIT = 100.0

    override val automatic: Boolean get() = checksVideosAutomatically

    override fun key(item: Post) = sizedKey(super.key(item), size(item))

    // Any verdict is better than none, but one of too few words must not stand in for a check the user can make.
    override fun sharedKeys(item: Post): List<String> {
        val transcript = super.key(item)
        val least = if (CreditLogin.canCheck) minOf(size(item) ?: ENOUGH_WORDS, ENOUGH_WORDS) else SIZES.last()
        return (listOf(null) + SIZES.filter { it in least until item.wordCount }).map { sizedKey(transcript, it) }
    }

    override fun credits(item: Post): Int = ceil((limit(item) ?: item.wordCount) / WORDS_PER_CREDIT).toInt()

    override fun check(item: Post): JSONObject {
        val limit = limit(item)
        val checked = if (limit == null) item else item.copy(text = item.text.firstWords(limit))
        return PangramApi.classifyText(Session.require(), checked).asFeedResult(excerpt = limit != null)
    }

    override fun forSharing(result: JSONObject) = result.asSharedResult()

    /** Null when all of [item] is checked. */
    private fun limit(item: Post): Int? = transcriptWordLimit?.coerceAtLeast(Pangram.minWords)?.takeIf { it < item.wordCount }

    private fun size(item: Post): Int? = limit(item)?.let { limit -> SIZES.first { it <= limit } }

    private fun sizedKey(transcript: String, size: Int?) = if (size == null) "$transcript:full" else "$transcript:first$size"
}

/** Every account has credits, also without a plan. */
private object CreditLogin : Login by Session {
    override val canCheck: Boolean get() = isSignedIn
}
