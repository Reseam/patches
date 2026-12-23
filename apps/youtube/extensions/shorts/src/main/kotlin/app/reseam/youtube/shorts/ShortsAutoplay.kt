// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

@file:JvmName("ShortsAutoplay")

package app.reseam.youtube.shorts

import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.player.EngagementPanel
import app.reseam.youtube.settings.ShortsSettings
import java.lang.ref.WeakReference

private var advance: Enum<*>? = null
private var repeat: Enum<*>? = null

private var shortsScreen = WeakReference<Any>(null)
private val chooseAgain: (String) -> Unit = { shortsScreen.get()?.let(::chooseRepeat) }

/** Leaving a Short whose comments are open breaks its page: scrolling back shows it without its title and buttons. */
@Export
fun shouldAutoplay(): Boolean =
    if (EngagementPanel.isShowing) false
    else if (YouTubeContext.mainActivity?.isInPictureInPictureMode == true) ShortsSettings.shortsAutoplayBackground.value
    else ShortsSettings.shortsAutoplay.value

@Export
fun changeRepeatBehavior(original: Enum<*>?): Enum<*>? {
    if (original == null) return null
    if (advance == null || repeat == null) {
        val behaviors = original.declaringJavaClass.enumConstants.associateBy { it.name }
        advance = behaviors["REEL_LOOP_BEHAVIOR_AUTO_ADVANCE"] ?: advance
        repeat = behaviors["REEL_LOOP_BEHAVIOR_REPEAT"] ?: repeat
    }
    return (if (shouldAutoplay()) advance else repeat) ?: original
}

/** YouTube chooses when a Short starts whether its player repeats it, too early to know about a panel. */
@Export
fun repeatChosen(screen: Any) {
    shortsScreen = WeakReference(screen)
    EngagementPanel.onChange.add(chooseAgain)
}

@Export external fun chooseRepeat(screen: Any)
