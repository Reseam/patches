// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("HoldSpeed")

package app.reseam.facebook.media

import android.view.MotionEvent
import android.view.View
import android.view.Window
import app.reseam.bundle.findActivity
import app.reseam.facebook.settings.PlaybackSettings
import app.reseam.runtime.Export
import java.lang.ref.WeakReference

private const val HOLD_SPEED = 2f
private const val NORMAL = 1f

internal var holding = false
private var player = WeakReference<Any>(null)

@Export external fun setSpeed(player: Any, speed: Float)

@Export
fun playing(current: Any) {
    player = WeakReference(current)
}

// Only the activity's window sees the finger lift once the long press fired, so its callback is wrapped until then.
@Export
fun start(view: View): Boolean {
    if (!PlaybackSettings.holdFor2x.value) return false
    val current = player.get() ?: return false
    val window = view.context.findActivity()?.window ?: return false
    holding = true
    setSpeed(current, HOLD_SPEED)
    val base = window.callback
    window.callback = object : Window.Callback by base {
        override fun dispatchTouchEvent(event: MotionEvent): Boolean {
            if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                window.callback = base
                holding = false
                // The speed setter's own hook turns normal speed back into a remembered one.
                setSpeed(current, NORMAL)
            }
            return base.dispatchTouchEvent(event)
        }
    }
    return true
}
