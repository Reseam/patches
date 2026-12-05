// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.swipe

import android.os.SystemClock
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
        get() = PlayerType.current == origin.playerType && EngagementPanel.openPanelId.isEmpty()

    private val engagePress = Runnable {
        if (eligible && samePlayer) {
            MotionEvent.obtain(
                    origin.time,
                    SystemClock.uptimeMillis(),
                    MotionEvent.ACTION_CANCEL,
                    origin.x,
                    origin.y,
                    0,
                )
                .useReleasing(MotionEvent::recycle, ::captureGesture)
        }
    }

    fun abort() {
        phase = Phase.IDLE
        adjustment = null
    }

    fun cancel() {
        abort()
        swipeMain.removeCallbacks(engagePress)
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
            swipeMain.removeCallbacks(engagePress)
            return captured
        }
        return if (event.actionMasked == MotionEvent.ACTION_MOVE) move(event) else captured
    }

    private fun endGesture(event: MotionEvent): Boolean {
        swipeMain.removeCallbacks(engagePress)
        val adjusted = adjustment
        if (event.actionMasked == MotionEvent.ACTION_UP && phase == Phase.ADJUSTING && adjusted != null) {
            adjusted.finish(owner, distance(adjusted, event))
        }
        return captured.also { abort() }
    }

    private fun move(event: MotionEvent): Boolean {
        val dx = event.x - origin.x
        val dy = origin.y - event.y
        if (!captured && !claimMovement(event, dx, dy)) return false
        val current = adjustment ?: chooseAdjustment(dx, dy) ?: return true
        if (phase != Phase.ADJUSTING) {
            val threshold = swipeNumber(PlayerControlsSettings.swipeThreshold, 30f, 5f, 200f) * density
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
        if (PlayerControlsSettings.swipePressToEngage.value) {
            swipeMain.postDelayed(engagePress, ViewConfiguration.getLongPressTimeout().toLong())
        }
    }

    private fun movedPastSlop(dx: Float, dy: Float) = max(abs(dx), abs(dy)) >= touchSlop

    private fun requested(dx: Float, dy: Float) = if (abs(dx) > abs(dy)) origin.horizontal else origin.vertical

    // Null until the finger has moved past the slop; a gesture held before it moved was engaged on purpose.
    private fun chooseAdjustment(dx: Float, dy: Float): SwipeAdjustment? {
        if (!movedPastSlop(dx, dy)) return null
        val chosen = requested(dx, dy)
        if (chosen == null) phase = Phase.DRAINING
        return chosen?.also { adjustment = it }
    }

    private fun claimMovement(event: MotionEvent, dx: Float, dy: Float): Boolean {
        // Claim movement before YouTube opens recommendations; the settings control adjustment.
        if (!movedPastSlop(dx, dy)) return false
        val held = event.eventTime - origin.time >= ViewConfiguration.getLongPressTimeout()
        // A held finger sliding sideways is YouTube's own slide to seek.
        val chosen = requested(dx, dy)?.takeUnless { it.horizontal && held }
        if (chosen == null || (PlayerControlsSettings.swipePressToEngage.value && !held)) {
            cancel()
            return false
        }
        adjustment = chosen
        captureGesture(event)
        return true
    }

    private fun captureGesture(event: MotionEvent) {
        if (captured) return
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
