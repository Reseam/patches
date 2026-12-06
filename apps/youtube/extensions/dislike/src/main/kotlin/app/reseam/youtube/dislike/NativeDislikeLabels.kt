// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.dislike

import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.mainThreadHandler
import app.reseam.youtube.settings.VideoSettings
import app.reseam.youtube.video.VideoInformation
import java.util.WeakHashMap

internal val nativeDislikeLabels = NativeDislikeLabels()

internal class NativeDislikeLabels {
    private val main = mainThreadHandler()
    private val labels = WeakHashMap<DislikeLabel, Unit>()
    @Volatile var regularVideoId = ""

    init {
        dislikeChanges.add(::refresh)
        ReseamPatches.bundle().settings.addOnChangeListener { key ->
            if (key == null || key.startsWith(VideoSettings.rydEnabled.key.removeSuffix("enabled")))
                refresh(null)
        }
    }

    private fun refresh(id: String?) {
        main.post {
            synchronized(labels) {
                labels.keys
                    .asSequence()
                    .filter { id == null || it.videoId == id }
                    .forEach { label ->
                        label.refreshAccessibility()
                        label.invalidateSelf()
                    }
            }
        }
    }

    fun newVideoLoaded(id: String) {
        if (id.isNotEmpty() && !VideoInformation.lastVideoIdIsShort) regularVideoId = id
    }

    fun add(label: DislikeLabel) {
        synchronized(labels) { labels[label] = Unit }
    }
}

internal fun observeNativeLikes(path: String, accessibility: String) {
    if (!VideoSettings.rydEnabled.value) return
    if (!path.startsWith("compactify_video_action_bar.e")) return
    if (nativeVoteButton(path) != NativeVoteButton.LIKE) return
    // The shared hook prefixes the optional accessibility identifier with a pipe.
    val description = accessibility.substringAfterLast('|')
    if (description.isBlank() || description.startsWith("id.")) return
    val id = nativeDislikeLabels.regularVideoId
    if (id.isNotEmpty())
        getFetchForVideoId(id).setNativeLikeCount(parseNativeLikeCount(description))
}

// YouTube writes the exact count with its own digits and grouping, which need not match the app locale's: Latin
// digits in Arabic, lakh groups in Hindi.
internal fun parseNativeLikeCount(description: String): Long {
    val number = groupedNumber.find(description) ?: return -1
    if (number.range.first > 0 && description[number.range.first - 1] in "-\u2212") return -1
    if ((number.range.last + 1 until description.length).any { description[it].isDigit() }) return -1
    return number.value.filter(Char::isDigit).fold(0L) { total, digit -> total * 10 + Character.digit(digit, 10) }
}

private const val GROUP_SEPARATOR = "[\\s.,'\u2019\u066c\u00a0\u202f]"

private val groupedNumber =
    Regex("\\p{Nd}+(?:$GROUP_SEPARATOR\\p{Nd}{2})*(?:$GROUP_SEPARATOR\\p{Nd}{3})+|\\p{Nd}+")
