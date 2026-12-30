// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.swipe

import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import app.reseam.bundle.useReleasing
import app.reseam.youtube.player.EngagementPanel
import app.reseam.youtube.player.PlayerType
import app.reseam.youtube.settings.PlayerControlsSettings
import kotlin.math.abs
import kotlin.math.max

internal class SwipeGesture(private val owner: SwipeState) {
    private enum class Phase {
        IDLE,
        PENDING,
        CAPTURED,
        ADJUSTING,
        DRAINING,
    }

    private val density = owner.activity.resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(owner.activity).scaledTouchSlop.toFloat()
    private var phase = Phase.IDLE
    private lateinit var origin: SwipeOrigin
    private var adjustment: SwipeAdjustment? = null
    var forwarding = false
        private set

    private val captured
        get() = phase == Phase.CAPTURED || phase == Phase.ADJUSTING || phase == Phase.DRAINING

    private val eligible
        get() = phase == Phase.PENDING || phase == Phase.CAPTURED || phase == Phase.ADJUSTING

    private val samePlayer
        get() = PlayerType.current == origin.playerType && !EngagementPanel.isShowing

    private val threshold
        get() = swipeNumber(PlayerControlsSettings.swipeThreshold, 30f, 5f, 200f) * density

    fun cancel() {
        phase = Phase.IDLE
        adjustment = null
    }

    fun touch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> return false.also { beginGesture(event) }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> return endGesture(event)
        }
        if (!eligible) return captured
        if (!samePlayer || event.pointerCount > 1) {
            // A cancelled downstream gesture must not receive an orphan UP.
            phase = if (captured) Phase.DRAINING else Phase.IDLE
            return captured
        }
        return if (event.actionMasked == MotionEvent.ACTION_MOVE) move(event) else captured
    }

    private fun endGesture(event: MotionEvent): Boolean {
        val adjusted = adjustment
        if (event.actionMasked == MotionEvent.ACTION_UP && phase == Phase.ADJUSTING && adjusted != null) {
            adjusted.finish(owner, distance(adjusted, event))
        }
        return captured.also { cancel() }
    }

    private fun move(event: MotionEvent): Boolean {
        val dx = event.x - origin.x
        val dy = origin.y - event.y
        if (!captured) {
            val moved = max(abs(dx), abs(dy))
            // Claim movement before YouTube opens recommendations; the settings control adjustment.
            if (moved < touchSlop) return false
            val held = event.eventTime - origin.time >= ViewConfiguration.getLongPressTimeout()
            // YouTube plays a held video faster, and seeks when the held finger slides sideways.
            val chosen = if (abs(dx) > abs(dy)) origin.horizontal?.takeUnless { held } else origin.vertical
            if (chosen == null || held != PlayerControlsSettings.swipePressToEngage.value) {
                cancel()
                return false
            }
            // YouTube would take a wavering finger for a drag that opens recommendations.
            if (held && moved < threshold) return true
            adjustment = chosen
            captureGesture(event)
        }
        val current = checkNotNull(adjustment) { "A claimed swipe adjusts something" }
        if (phase != Phase.ADJUSTING) {
            if (abs(if (current.horizontal) dx else dy) < threshold) return true
            // Measure from where the threshold was crossed so the dead zone is not applied as a jump.
            phase = Phase.ADJUSTING
            origin = origin.copy(x = event.x, y = event.y)
        }
        current.adjust(owner, distance(current, event))
        return true
    }

    private fun distance(adjustment: SwipeAdjustment, event: MotionEvent) =
        if (adjustment.horizontal) event.x - origin.x else origin.y - event.y

    private fun beginGesture(event: MotionEvent) {
        cancel()
        val start = captureSwipeOrigin(owner, event, density) ?: return
        origin = start
        phase = Phase.PENDING
    }

    private fun captureGesture(event: MotionEvent) {
        phase = Phase.CAPTURED
        MotionEvent.obtain(event)
            .apply { action = MotionEvent.ACTION_CANCEL }
            .useReleasing(MotionEvent::recycle) { cancel ->
                forwarding = true
                try {
                    owner.activity.dispatchTouchEvent(cancel)
                } finally {
                    forwarding = false
                }
            }
        if (PlayerControlsSettings.swipeHapticFeedback.value)
            owner.overlay.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}
