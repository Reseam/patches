// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Transcript")

package app.reseam.youtube.playerui

import android.app.AlertDialog
import android.content.Context
import android.text.format.DateUtils
import android.view.View
import android.widget.Toast
import app.reseam.bundle.Logger
import app.reseam.bundle.copyToClipboard
import app.reseam.bundle.postToMainThread
import app.reseam.bundle.saveToDownloads
import app.reseam.bundle.showToast
import app.reseam.runtime.Export
import app.reseam.savetodevice.safeFileName
import app.reseam.youtube.captions.Cue
import app.reseam.youtube.captions.downloadCues
import app.reseam.youtube.controls.playerControlButton
import app.reseam.youtube.core.InnerTube
import app.reseam.youtube.settings.PlayerControlsSettings
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.video.VideoInformation
import kotlin.concurrent.thread

@Export
fun initialize(root: View) {
    playerControlButton(root, "reseam_transcript_button", enabled = { PlayerControlsSettings.transcript.value }) { showMenu(it.context) }
}

private fun showMenu(context: Context) {
    val videoId = VideoInformation.videoId
    val url = currentTrack(videoId)?.patch_getUrl() ?: return context.showToast(YouTubeStrings.transcriptUnavailable, Toast.LENGTH_SHORT)
    val actions =
        listOf<Pair<String, (List<Cue>) -> Unit>>(
            YouTubeStrings.transcriptCopy to { context.copyToClipboard(it.text(), YouTubeStrings.transcriptCopied) },
            YouTubeStrings.transcriptCopyWithTimes to { context.copyToClipboard(it.textWithTimes(), YouTubeStrings.transcriptCopied) },
            YouTubeStrings.transcriptSave to { context.save(videoId, it.textWithTimes()) },
        )
    AlertDialog.Builder(context)
        .setTitle(YouTubeStrings.transcriptTitle)
        .setItems(actions.map { it.first }.toTypedArray()) { _, which -> context.load(url, actions[which].second) }
        .show()
}

/** Runs [use] off the main thread. */
private fun Context.load(url: String, use: (List<Cue>) -> Unit) {
    thread(name = "Reseam-Transcript") {
        try {
            use(downloadCues(url))
        } catch (exception: Exception) {
            Logger.error(exception) { "Transcript failed" }
            toast(YouTubeStrings.transcriptFailed)
        }
    }
}

private val Cue.line: String
    get() = text.replace('\n', ' ')

private fun List<Cue>.text() = joinToString("\n") { it.line }

private fun List<Cue>.textWithTimes() = joinToString("\n") { "[${DateUtils.formatElapsedTime(it.start / 1000)}] ${it.line}" }

private fun Context.save(videoId: String, text: String) {
    val name = "${safeFileName(InnerTube.title(videoId) ?: videoId)}.txt"
    saveToDownloads(name, "text/plain", text.toByteArray())
    toast(YouTubeStrings.transcriptSaved(name))
}

private fun Context.toast(message: String) = postToMainThread { showToast(message, Toast.LENGTH_SHORT) }
