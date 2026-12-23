// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

private const val ANSWER_MILLISECONDS = 3_000L
private const val SEEK_MILLISECONDS = 5_000L
private const val LOAD_MILLISECONDS = 30_000L

/** What [receiver] plays. */
internal class DeviceSide(private val receiver: CastReceiver) {
    private var side = Side(ANSWER_MILLISECONDS, false)
    private var loaded = ""
    private var loadUntil: Long? = null

    val isLoading: Boolean
        get() = loadUntil != null

    val isPlaying: Boolean
        get() = side.running

    fun position(now: Long): Long = side.position(now)

    fun isPlaced(now: Long): Boolean = side.isPlaced(now)

    fun wasSwitched(now: Long): Boolean = side.wasSwitched(side.running, now)

    fun isOverdue(now: Long): Boolean = loadUntil?.let { now > it } ?: false

    fun load(media: CastMedia, position: Long, play: Boolean, now: Long) {
        // Reports name their video, so only one that is loaded again can still be reported where it was before.
        val left = if (media.id == loaded) position(now) else position
        loaded = media.id
        loadUntil = now + LOAD_MILLISECONDS
        side = Side(ANSWER_MILLISECONDS, play, left).apply { moveTo(position, now, LOAD_MILLISECONDS) }
        receiver.load(media, position, play)
    }

    fun finishLoading(now: Long) {
        if (!isLoading) return
        loadUntil = null
        side.settle(now)
    }

    /** Lets go of the video before the next one is loaded. */
    fun leave(now: Long) {
        loadUntil = null
        if (side.switchTo(play = false, now)) receiver.pause()
    }

    fun end(play: Boolean, now: Long) {
        side.setRunning(false, now)
        side.settle(now, play)
    }

    /** Whether a report still tells where playback was before the video was loaded. */
    fun isStale(status: ReceiverStatus, at: Long): Boolean = isLoading && side.isStale(status.position, at)

    /** Takes over what the device reported [at] this time, and returns whether someone moved it. */
    fun take(status: ReceiverStatus, at: Long): Boolean {
        side.setRunning(status.state == ReceiverState.PLAYING, at)
        return side.report(status.position, at)
    }

    /** Returns whether it has to be told. */
    fun switchTo(play: Boolean, now: Long): Boolean = side.switchTo(play, now)

    fun tell(play: Boolean) = if (play) receiver.play() else receiver.pause()

    fun seek(position: Long, now: Long) {
        receiver.seek(position)
        side.moveTo(position, now, SEEK_MILLISECONDS)
    }
}
