// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.tiktok.feed

import com.ss.android.ugc.aweme.feed.model.Aweme
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeUnit.DAYS
import java.util.concurrent.TimeUnit.SECONDS

private val hashtag = Regex("#([\\p{L}\\p{N}_]+)")
private val separators = Regex("[\\s,]+")

internal enum class Limit(val matches: (Aweme, String) -> Boolean) {
    AUTHORS({ aweme, value ->
        val author = aweme.author?.uniqueId?.lowercase()
        author != null && lines(value).any { it.removePrefix("@").lowercase() == author }
    }),
    HASHTAGS({ aweme, value ->
        val hidden = lines(value).mapTo(HashSet()) { it.removePrefix("#").lowercase() }
        hashtag.findAll(aweme.desc.orEmpty()).any { it.groupValues[1].lowercase() in hidden }
    }),
    KEYWORDS({ aweme, value -> containsAny(aweme.desc, value) }),
    SOUNDS({ aweme, value -> containsAny(aweme.music?.musicName, value) }),
    ONLY_REGIONS({ aweme, value ->
        aweme.region.let { it != null && it.uppercase() !in regions(value) }
    }),
    HIDDEN_REGIONS({ aweme, value -> aweme.region?.uppercase() in regions(value) }),
    MINIMUM_VIEWS({ aweme, value -> below(aweme.statistics?.playCount, number(value)) }),
    MAXIMUM_VIEWS({ aweme, value -> above(aweme.statistics?.playCount, number(value)) }),
    MINIMUM_LIKES({ aweme, value -> below(aweme.statistics?.diggCount, number(value)) }),
    MAXIMUM_LIKES({ aweme, value -> above(aweme.statistics?.diggCount, number(value)) }),
    MAXIMUM_AGE_DAYS({ aweme, value -> above(aweme.age, millis(value, DAYS)) }),
    MINIMUM_LENGTH_SECONDS({ aweme, value -> below(aweme.length, millis(value, SECONDS)) }),
    MAXIMUM_LENGTH_SECONDS({ aweme, value -> above(aweme.length, millis(value, SECONDS)) }),
}

private val Aweme.age: Long?
    get() = createTime.takeIf { it > 0 }?.let { System.currentTimeMillis() - SECONDS.toMillis(it) }

private val Aweme.length: Long?
    get() = video?.duration?.takeIf { it > 0 }?.toLong()

private fun lines(value: String) = value.lines().map { it.trim() }.filter { it.isNotEmpty() }

private fun regions(value: String) =
    value.split(separators).filter { it.isNotEmpty() }.mapTo(HashSet()) { it.uppercase() }

private fun number(value: String): Long? = value.trim().toLongOrNull()

private fun millis(value: String, unit: TimeUnit): Long? = number(value)?.let(unit::toMillis)

private fun containsAny(text: String?, value: String) =
    text != null && lines(value).any { text.contains(it, ignoreCase = true) }

private fun below(amount: Long?, minimum: Long?) =
    amount != null && minimum != null && amount < minimum

private fun above(amount: Long?, maximum: Long?) =
    amount != null && maximum != null && amount > maximum
