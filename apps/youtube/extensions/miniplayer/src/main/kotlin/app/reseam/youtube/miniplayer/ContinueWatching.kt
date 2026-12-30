// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ContinueWatching")

package app.reseam.youtube.miniplayer

import android.content.Intent
import app.reseam.bundle.Logger
import app.reseam.bundle.postToMainThread
import app.reseam.runtime.Export
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Menus
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.core.debug
import app.reseam.youtube.core.number
import app.reseam.youtube.core.string
import app.reseam.youtube.navigation.Commands
import app.reseam.youtube.player.PlayerType
import app.reseam.youtube.player.WatchPage
import app.reseam.youtube.settings.PlayerSettings
import app.reseam.youtube.video.VideoInformation
import kotlin.math.abs

// Shows a video in the miniplayer. Marked as paused it only shows the title, thumbnail and position, and
// loads the video once tapped; that is the miniplayer Premium members get at startup.
private const val SHOW_MINIPLAYER = 339694216
private const val VIDEO_COMMAND = 2
private const val PAUSED = 3
private const val BYLINE = 4

// PlayerResponse.videoDetails.
private const val DETAILS_ID = 1
private const val DETAILS_TITLE = 15
private const val DETAILS_LENGTH = 16
private const val DETAILS_IS_LIVE = 17
private const val DETAILS_CHANNEL = 33
private const val RECENT_VIDEOS = 8

private const val SAVE_INTERVAL_SECONDS = 5
private const val STARTED_SECONDS = 10
private const val FINISHED_FRACTION = 0.95

private val recentVideos = ArrayDeque<UnfinishedVideo>()
private var savedAt = -1L
private var untouchedOffer = false

private val isAlways: Boolean
    get() = PlayerSettings.continueWatching.value == "ALWAYS"

/** Returns true to turn down YouTube's offer to continue a video, which Premium members get. */
@Export
fun onShowMiniplayer(command: ByteArray): Boolean {
    val miniplayer = Proto.bytes(command, SHOW_MINIPLAYER) ?: return false
    if (Proto.number(miniplayer, PAUSED, 0) == 0L) return false
    if (PlayerSettings.continueWatching.value == "OFF") return true
    // The compact miniplayer otherwise takes these from the video, which has not loaded yet.
    setMetadata(text(miniplayer, TITLE), text(miniplayer, listOf(BYLINE)))
    return false
}

private fun text(message: ByteArray, path: List<Int>): String? =
    ProtoTree.bytesAt(message, path + FIRST_RUN)?.decodeToString()

/** YouTube does not offer the video that was closed last again, even one that was resumed and watched on. */
@Export
fun skipsClosedVideo(original: Boolean): Boolean = original && !isAlways

@Export
fun wantsVideoDetails(): Boolean = isAlways

@Export
fun onVideoDetails(details: ByteArray) {
    val fields = Proto.fields(details)
    val id = fields.string(DETAILS_ID) ?: return
    synchronized(recentVideos) {
        recentVideos.removeAll { it.id == id }
        if (fields.number(DETAILS_IS_LIVE) == 1L) return
        recentVideos.addLast(
            UnfinishedVideo(
                id,
                fields.string(DETAILS_TITLE).orEmpty(),
                fields.string(DETAILS_CHANNEL).orEmpty(),
                fields.number(DETAILS_LENGTH) ?: 0,
                positionSeconds = 0,
            )
        )
        while (recentVideos.size > RECENT_VIDEOS) recentVideos.removeFirst()
    }
}

@Export
fun onProgress(time: Long) {
    if (!isAlways || PlayerType.current.isNoneOrHidden || PlayerType.current == PlayerType.INLINE_MINIMAL) return
    untouchedOffer = false
    val position = time / 1000
    if (position < STARTED_SECONDS || position / SAVE_INTERVAL_SECONDS == savedAt) return
    val video = synchronized(recentVideos) { recentVideos.firstOrNull { it.id == VideoInformation.videoId } } ?: return
    // An ad plays under the ID of the video it interrupts.
    if (abs(VideoInformation.videoLength / 1000 - video.lengthSeconds) > 1) return
    savedAt = position / SAVE_INTERVAL_SECONDS
    val finished = position >= video.lengthSeconds * FINISHED_FRACTION
    UnfinishedVideoStore.video = if (finished) null else video.copy(positionSeconds = position)
}

/** Offers the video when YouTube is opened by its icon; links, notifications and shortcuts open something else. */
@Export
fun onLaunch(intent: Intent?) {
    if (!isAlways || intent?.action != Intent.ACTION_MAIN) return
    val video = UnfinishedVideoStore.video ?: return
    postToMainThread {
        if (WatchPage.current != WatchPage.CLOSED) return@postToMainThread
        Logger.debug { "Offering to continue $video" }
        untouchedOffer = Commands.route(showMiniplayer(video))
        WatchPage.onChange.add(forgetTurnedDownVideo)
    }
}

// Leaving YouTube closes the page too, but then YouTube is no longer in front.
private val forgetTurnedDownVideo = { page: WatchPage ->
    if (page == WatchPage.CLOSED && untouchedOffer && YouTubeContext.mainActivity?.hasWindowFocus() == true) UnfinishedVideoStore.video = null
    if (page != WatchPage.MINIMIZED) untouchedOffer = false
}

private fun showMiniplayer(video: UnfinishedVideo): Proto.Writer =
    Proto.Writer().message(SHOW_MINIPLAYER) {
        message(VIDEO_COMMAND) {
            message(Endpoints.WATCH) {
                string(Endpoints.WATCH_VIDEO_ID, video.id)
                float(Endpoints.WATCH_START_SECONDS, video.positionSeconds.toFloat())
                float(Endpoints.WATCH_END_SECONDS, video.lengthSeconds.toFloat())
                message(WATCH_NEXT) { message(WATCH_NEXT_BYTES) { message(1, watchNext(video)) } }
            }
        }
        number(PAUSED, 1)
        bytes(BYLINE, Menus.text(video.channel))
    }

// A watch command can carry the start of its watch page, from which the paused miniplayer takes title and thumbnail.
private const val WATCH_NEXT = 128119224
private const val WATCH_NEXT_BYTES = 128400768
private const val CONTENTS = 7
private const val THUMBNAIL = 29
private const val SINGLE_COLUMN = 51779735
private const val SECTIONS = 49399797
private const val VIDEO_METADATA_SECTION = 216561405
private const val VIDEO_METADATA = 218178449
private val TITLE = listOf(
    VIDEO_COMMAND, Endpoints.WATCH, WATCH_NEXT, WATCH_NEXT_BYTES, 1,
    CONTENTS, SINGLE_COLUMN, 1, SECTIONS, 1, VIDEO_METADATA_SECTION, 1, VIDEO_METADATA, 1,
)
private val FIRST_RUN = listOf(1, 1)

private fun watchNext(video: UnfinishedVideo): Proto.Writer =
    Proto.Writer()
        .message(CONTENTS) {
            message(SINGLE_COLUMN) {
                message(1) {
                    message(SECTIONS) {
                        message(1) {
                            message(VIDEO_METADATA_SECTION) {
                                message(1) { message(VIDEO_METADATA) { bytes(1, Menus.text(video.title)) } }
                            }
                        }
                    }
                }
            }
        }
        .message(THUMBNAIL) {
            message(1) {
                string(1, "https://i.ytimg.com/vi/${video.id}/mqdefault.jpg")
                number(2, 320)
                number(3, 180)
            }
        }
