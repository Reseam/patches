// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.hidelayout

import app.reseam.runtime.Export
import app.reseam.runtime.TextValue
import app.reseam.youtube.litho.Filter
import app.reseam.youtube.litho.FilterRule
import app.reseam.youtube.litho.VideoLockup
import app.reseam.youtube.settings.FilterSettings
import java.util.WeakHashMap

// A hidden root alone comes back when the feed is laid out again, such as after a rotation, so every component
// of the card is hidden.
@Export
class DurationFilter : Filter() {
    init {
        addPathCallbacks(FilterRule(null, "${VideoLockup.TREE}.e") { isOutsideLengthCached(it.buffer) })
    }
}

// All components of a card share its tree, so the card is read once.
private val decisions = WeakHashMap<ByteArray, Boolean>()

private fun isOutsideLengthCached(tree: ByteArray): Boolean =
    synchronized(decisions) { decisions[tree] } ?: isOutsideLength(tree).also { synchronized(decisions) { decisions[tree] = it } }

private fun isOutsideLength(tree: ByteArray): Boolean {
    val shortest = minutes(FilterSettings.hideVideosShorterThan)
    val longest = minutes(FilterSettings.hideVideosLongerThan)
    if (shortest == null && longest == null) return false
    val seconds = VideoLockup.of(tree)?.durationSeconds ?: return false
    return (shortest != null && seconds < shortest * 60) || (longest != null && seconds > longest * 60)
}

private fun minutes(setting: TextValue): Long? = setting.value.toLongOrNull()?.takeIf { it > 0 }
