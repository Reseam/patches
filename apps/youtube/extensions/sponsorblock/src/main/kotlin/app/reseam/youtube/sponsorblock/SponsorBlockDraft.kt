// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.sponsorblock

import android.app.AlertDialog
import android.media.AudioManager
import android.text.InputType
import android.view.KeyEvent
import android.widget.EditText
import android.widget.LinearLayout
import app.reseam.bundle.dpToPx
import app.reseam.youtube.core.pressMediaKey
import app.reseam.youtube.core.showToast
import app.reseam.youtube.player.VideoState
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.sponsorblock.common.Segment
import app.reseam.youtube.sponsorblock.common.executeSponsorBlockRequest
import app.reseam.youtube.sponsorblock.common.requestSponsorBlock
import app.reseam.youtube.video.VideoInformation
import app.reseam.youtube.video.VideoQuality
import java.util.Locale

private const val PREVIEW_LEAD = 2000L

internal class SponsorBlockDraft(private val overlay: SponsorBlockOverlay) {
    private val context
        get() = overlay.context

    private data class Marks(val videoId: String, val start: Long? = null, val end: Long? = null)

    private var marks = Marks("")
        get() = field.takeIf { it.videoId == SponsorBlockSession.videoId } ?: Marks(SponsorBlockSession.videoId)
        set(value) {
            field = value
            overlay.refreshPanel()
        }

    val start
        get() = marks.start

    val end
        get() = marks.end

    private val audio = context.getSystemService(AudioManager::class.java)

    /** The start of a segment, and its end once it has a start. */
    fun mark() = if (start == null) markStart() else markEnd()

    fun markStart() {
        val now = SponsorBlockPlayback.estimatedTime
        marks = marks.copy(start = now, end = end?.takeIf { it > now })
    }

    fun markEnd() {
        val now = SponsorBlockPlayback.estimatedTime
        marks = marks.copy(start = start?.takeIf { it < now }, end = now)
    }

    fun discard() {
        marks = Marks(marks.videoId)
        SponsorBlockSkips.preview = null
    }

    fun stepFrame(direction: Int) = step(direction * 1000L / VideoQuality.frameRate)

    fun step(millis: Long) {
        val target = (SponsorBlockPlayback.estimatedTime + millis).coerceIn(0, VideoInformation.videoLength)
        if (VideoState.current == VideoState.PLAYING) audio.pressMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE)
        if (VideoInformation.seekTo(target)) SponsorBlockPlayback.position.sample(target)
    }

    fun preview() {
        val from = checkNotNull(start) { "The preview needs a start" }
        SponsorBlockSkips.preview = end?.let { from..it }
        VideoInformation.seekTo(from - PREVIEW_LEAD)
        if (VideoState.current != VideoState.PLAYING) audio.pressMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY)
    }

    fun submit() = chooseSponsorBlockCategory(context, ::confirmSubmission)

    fun typeTimes() {
        val fields =
            LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(resources.dpToPx(20f), 0, resources.dpToPx(20f), 0)
            }
        val from = timeField(YouTubeStrings.sponsorblockStartSeconds, start, fields)
        val to = timeField(YouTubeStrings.sponsorblockEndSeconds, end, fields)
        val dialog =
            AlertDialog.Builder(context)
                .setTitle(YouTubeStrings.sponsorblockSegmentTimes)
                .setView(fields)
                .setNegativeButton(YouTubeStrings.sponsorblockCancel, null)
                .setPositiveButton(YouTubeStrings.sponsorblockOk, null)
                .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { if (readTimes(from, to)) dialog.dismiss() }
        }
        dialog.show()
    }

    private fun confirmSubmission(category: Segment.Category) {
        val id = marks.videoId
        val from = start ?: return
        val to = if (category == Segment.Category.HIGHLIGHT) from else end
        if (to == null) return showToast(YouTubeStrings.sponsorblockInvalidTimes)
        val duration = VideoInformation.videoLength
        AlertDialog.Builder(context)
            .setTitle(YouTubeStrings.sponsorblockSubmitCategory(category.title))
            .setMessage(YouTubeStrings.sponsorblockSubmissionMessage(exactSeconds(from), exactSeconds(to)))
            .setNegativeButton(YouTubeStrings.sponsorblockCancel, null)
            .setNeutralButton(YouTubeStrings.sponsorblockEditTimes) { _, _ -> typeTimes() }
            .setPositiveButton(YouTubeStrings.sponsorblockSubmit) { _, _ ->
                executeSponsorBlockRequest {
                    try {
                        requestSponsorBlock(
                            "POST",
                            "/api/skipSegments",
                            "userID" to sponsorBlockUserId(),
                            "videoID" to id,
                            "category" to category.key,
                            "startTime" to (from / 1000.0).toString(),
                            "endTime" to (to / 1000.0).toString(),
                            "actionType" to if (category == Segment.Category.HIGHLIGHT) "poi" else "skip",
                            "videoDuration" to (duration / 1000.0).toString(),
                        )
                        overlay.post {
                            if (id == marks.videoId && start == from) discard()
                        }
                        showToast(YouTubeStrings.sponsorblockSegmentSubmitted)
                    } catch (error: Exception) {
                        showToast(YouTubeStrings.sponsorblockSubmissionFailed(error.message.toString()))
                    }
                }
            }
            .show()
    }

    private fun timeField(label: String, time: Long?, parent: LinearLayout): EditText =
        EditText(context).apply {
            hint = label
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            if (time != null) setText(exactSeconds(time))
            parent.addView(this)
        }

    private fun readTimes(from: EditText, to: EditText): Boolean {
        val times = listOf(from, to).map { field -> field.text.toString().toDoubleOrNull()?.let { Math.round(it * 1000) } }
        val (start, end) = times
        val valid = start != null && start < (end ?: Long.MAX_VALUE) && times.all { it == null || it <= VideoInformation.videoLength }
        if (valid) marks = marks.copy(start = start, end = end) else showToast(YouTubeStrings.sponsorblockInvalidTimes)
        return valid
    }
}

internal fun formatExactTime(millis: Long): String =
    String.format(Locale.US, "%s.%03d", formatSponsorBlockDuration(millis / 1000), millis % 1000)

private fun exactSeconds(millis: Long): String = String.format(Locale.ROOT, "%.3f", millis / 1000.0)
