// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

import kotlin.math.abs

private const val MOVE = 1_500L
private const val NEAR = 2_000L
private const val SLACK = 500L

/**
 * What one side does and is meant to do. A command takes up to [answer] to show in its reports, which until then are
 * about the time before.
 */
internal class Side(private val answer: Long, private var expected: Boolean, private var position: Long = 0) {
    var running = false
        private set

    private var settledAt = 0L

    // Playback is at [position] since [clock]. The last report can be from before it paused.
    private var reported = 0L
    private var clock = 0L

    // Where the last move left from, unless its target is about the same. Reports show the move by [placedAt].
    private var left: Long? = null
    private var leftAt = 0L
    private var placedAt = 0L
    private var commanded = false

    /** Whether someone switched it on or off, rather than this. */
    fun wasSwitched(actual: Boolean, now: Long): Boolean {
        if (now < settledAt || actual == expected) return false
        expected = actual
        return true
    }

    /** Whether it has to be told. */
    fun switchTo(play: Boolean, now: Long): Boolean {
        if (play == expected) return false
        expected = play
        settledAt = now + answer
        return true
    }

    /** Takes what it does now as what it was told. */
    fun settle(now: Long, state: Boolean = running) {
        expected = state
        settledAt = now
        placedAt = now
    }

    fun setRunning(value: Boolean, now: Long) {
        if (value == running) return
        position = position(now)
        clock = now
        running = value
    }

    fun position(now: Long): Long = if (running) position + now - clock else position

    /** Moves it to [target], which its reports show within [wait]. */
    fun moveTo(target: Long, now: Long, wait: Long) {
        commanded = true
        leave(target, now, wait)
        place(target, now)
    }

    private fun leave(target: Long, now: Long, wait: Long) {
        left = position(now).takeIf { abs(it - target) > NEAR }
        leftAt = now
        placedAt = now + wait
    }

    private fun place(time: Long, now: Long) {
        reported = time
        position = time
        clock = now
    }

    fun isPlaced(now: Long): Boolean = now >= placedAt

    /** Whether a report still tells where playback was before the last move. */
    fun isStale(time: Long, now: Long): Boolean {
        val left = left ?: return false
        return !isPlaced(now) && time in left - NEAR..left + (now - leftAt) + NEAR && abs(time - position(now)) > NEAR
    }

    /** Takes a report, and returns whether someone moved it there rather than that it got there by playing or stalling. */
    fun report(time: Long, at: Long, speed: Float = 1f): Boolean {
        if (isStale(time, at)) return false
        val played = if (running) ((at - clock) * speed).toLong().coerceAtLeast(0) else 0
        // A command can end up a little off its target.
        val slack = if (commanded && !isPlaced(at)) NEAR else SLACK
        val moved = time !in reported - slack..position + played + slack
        if (moved) {
            commanded = false
            leave(time, at, MOVE)
        } else if (commanded) left = null
        place(time, at)
        return moved
    }
}
