// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.postfilters

import android.os.SystemClock
import app.reseam.bundle.Logger
import app.reseam.bundle.objects
import app.reseam.bundle.strings
import app.reseam.x.api.ApiObserver
import app.reseam.x.api.account
import app.reseam.x.api.fetch
import app.reseam.x.settings.TimelineSettings
import java.util.WeakHashMap
import org.json.JSONObject

/** A word or phrase the user muted in X. */
internal class MutedWord(word: String, val sparesFollowed: Boolean) {
    // X mutes whole words. Scripts written without spaces have no word edges to look for.
    private val pattern =
        if (UNSPACED_SCRIPTS.containsMatchIn(word)) Regex(Regex.escape(word), RegexOption.IGNORE_CASE)
        else Regex("(?<![\\p{L}\\p{N}_])${Regex.escape(word)}(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE)

    fun isIn(text: String): Boolean = pattern.containsMatchIn(text)

    private companion object {
        val UNSPACED_SCRIPTS = Regex("[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}\\p{IsThai}\\p{IsLao}\\p{IsKhmer}\\p{IsMyanmar}]")
    }
}

/** Each account's muted words, read from X's API and kept current by every answer that lists them. */
internal object MutedWords : ApiObserver {
    private const val HOME = "home_timeline"
    private const val FOLLOWED_EXEMPT = "exclude_following_accounts"
    private const val RETRY_MS = 60_000L

    override val path = "/1.1/mutes/keywords/"

    override val isEnabled: Boolean
        get() = TimelineSettings.hideMutedWords.value

    private val words = WeakHashMap<Any?, List<MutedWord>>()

    // Every timeline response asks for the words, so a failed fetch waits before it is tried again.
    private val failedAt = WeakHashMap<Any?, Long>()

    @Synchronized
    fun get(): List<MutedWord> {
        val waiting = failedAt[account]?.let { SystemClock.elapsedRealtime() - it < RETRY_MS } == true
        if (account !in words && !waiting) {
            runCatching { fetch("${path}list.json") }.onFailure {
                failedAt[account] = SystemClock.elapsedRealtime()
                Logger.warn(it) { "Muted words are unavailable" }
            }
        }
        return words[account].orEmpty()
    }

    @Synchronized
    override fun observe(answer: JSONObject) {
        val listed = answer.optJSONArray("muted_keywords") ?: return
        // The rest are muted in notifications alone.
        words[account] = listed.objects().filter { HOME in it.getJSONArray("mute_surfaces").strings() }
            .map { MutedWord(it.getString("keyword"), FOLLOWED_EXEMPT in it.getJSONArray("mute_options").strings()) }
    }
}
