// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.playerui

import android.net.Uri
import android.util.Base64
import app.reseam.runtime.Export
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.core.bytes
import app.reseam.youtube.core.string
import app.reseam.youtube.litho.Filter
import app.reseam.youtube.settings.PlayerSettings
import app.reseam.youtube.settings.YouTubeStrings

private val ACTION_BAR = listOf(1, 168777401, 5, 413471385, 1, 2185, 1)
private const val BUTTON = 10
private const val MORE_ACTIONS = 37098
private const val ROW = 2
private const val ROW_BUTTON = 461054335
private const val ROW_ICON = 2
private const val ROW_TITLE = 3
private const val ROW_ACCESSIBILITY = 5
private val ROW_COMMAND = listOf(4, 170382688, 1, 169495254)
private const val REPORT = 138681778
private const val SAVE = 60666189
private const val SHOW_PANEL = 443434441
private const val SAVE_PANEL = "PAadd_to_playlist"
private const val SAVE_PANEL_LOG_ID = 264491L
private const val SAVE_PANEL_VIDEO = 111

/** YouTube leaves Save out of More actions for videos made for kids, but still saves them when asked. */
@Export
class SaveKidsVideos : Filter() {
    init {
        addTreeRewrite("compactify_video_action_bar") { if (PlayerSettings.saveKidsVideos.value) withSaveRow(it) else it }
    }
}

private fun withSaveRow(tree: ByteArray): ByteArray {
    if (ProtoTree.messageWith(tree, SAVE) != null) return tree
    val videoId = ProtoTree.messageWith(tree, Endpoints.LIKE)
        ?.let { ProtoTree.bytesAt(it, listOf(Endpoints.LIKE, 2, 1)) }?.decodeToString() ?: return tree
    return ProtoTree.rewriteAt(tree, ACTION_BAR + BUTTON + MORE_ACTIONS) { menu ->
        val report = Proto.fields(menu).filter { it.number == ROW }.mapNotNull { it.bytes }.firstOrNull { row ->
            ProtoTree.bytesAt(row, listOf(ROW_BUTTON) + ROW_COMMAND + REPORT) != null
        }
        if (report == null) menu else Proto.Writer().bytes(ROW, saveRow(report, videoId)).toByteArray() + menu
    }
}

private fun saveRow(report: ByteArray, videoId: String): ByteArray =
    ProtoTree.rewriteAt(report, listOf(ROW_BUTTON)) { button ->
        val title = YouTubeStrings.saveKidsVideosRow.encodeToByteArray()
        val icon = checkNotNull(Proto.fields(button).string(ROW_ICON)).replace("_flag_", "_bookmark_").encodeToByteArray()
        val row = Proto.rewriteLength(button) { number, value ->
            when (number) {
                ROW_ICON -> icon
                ROW_TITLE, ROW_ACCESSIBILITY -> title
                else -> value
            }
        }
        ProtoTree.rewriteAt(row, ROW_COMMAND) { command ->
            Proto.replace(command, mapOf(REPORT to null, SHOW_PANEL to savePanel(videoId)))
        }
    }

/** Opens the playlist sheet, as Save to playlist does in search. */
private fun savePanel(videoId: String): ByteArray {
    val video = Proto.Writer().message(SAVE_PANEL_VIDEO, Proto.Writer().string(1, videoId)).toByteArray()
    val panel = Proto.Writer().string(2, SAVE_PANEL).string(3, Uri.encode(Base64.encodeToString(video, Base64.URL_SAFE or Base64.NO_WRAP)))
    return Proto.Writer().message(1, Proto.Writer().message(2, panel).number(4, SAVE_PANEL_LOG_ID)).toByteArray()
}
