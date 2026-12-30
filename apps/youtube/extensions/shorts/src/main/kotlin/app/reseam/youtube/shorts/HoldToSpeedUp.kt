// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("HoldToSpeedUp")

package app.reseam.youtube.shorts

import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.Window
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.settings.ShortsSettings
import app.reseam.youtube.speed.getTapAndHoldSpeed
import java.lang.ref.WeakReference

private var playback = WeakReference<Any>(null)
private var holding = false

@Export fun isAvailable(original: Boolean): Boolean = original || ShortsSettings.holdToSpeedUpShorts.value

@Export
fun setPlayback(current: Any) {
    playback = WeakReference(current)
}

/** Speeds up on releases that only open the Short's menu for a hold. */
@Export
fun start(): Boolean {
    if (!ShortsSettings.holdToSpeedUpShorts.value) return false
    if (holding) return true
    val playback = playback.get() ?: return false
    val window = YouTubeContext.mainActivity?.window ?: return false
    val speedBefore = speed(playback)
    holding = true
    setSpeed(playback, getTapAndHoldSpeed())
    window.decorView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    window.onTouchEnd {
        holding = false
        setSpeed(playback, speedBefore)
    }
    return true
}

/** The Shorts pager takes the touch away from the page during a hold, so only the window sees the finger lift. */
private fun Window.onTouchEnd(action: () -> Unit) {
    val original = callback
    callback = object : Window.Callback by original {
        override fun dispatchTouchEvent(event: MotionEvent): Boolean {
            if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                callback = original
                action()
            }
            return original.dispatchTouchEvent(event)
        }
    }
}

@Export external fun speed(playback: Any): Float

@Export external fun setSpeed(playback: Any, speed: Float)
