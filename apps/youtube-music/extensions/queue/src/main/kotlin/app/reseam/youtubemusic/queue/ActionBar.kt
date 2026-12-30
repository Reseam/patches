// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtubemusic.queue

import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree

private val ACTION_BAR = listOf(14, 78882851, 57, 153515154, 172660663, 1, 168777401, 5, 389155117)
private const val BUTTONS = 4
private const val BUTTON_ELEMENT = 10

private const val BUTTON = 461054335
private const val BUTTON_ICON = 2
private const val BUTTON_TITLE = 3
private const val BUTTON_TAP = 4
private const val BUTTON_STATE = 14
private const val BUTTON_DISABLED_TAP = 38
private const val COMMAND = 169495254

private val LIKE_BUTTONS = ACTION_BAR + listOf(BUTTONS, BUTTON_ELEMENT, 484586709, 1, 484585818, 1, 479644279)
// The like button before a tap; the other one is it after a tap.
private const val NOT_LIKED = 1
private val LIKED_VIDEO = listOf(NOT_LIKED, BUTTON, BUTTON_TAP, COMMAND, Endpoints.LIKE, 2, 1)

private const val LYRICS_ICON = "_quote_"
private const val OPEN_PANEL = 138681778
private const val PANEL = 138681066
private val OPEN_PANEL_UPDATE = listOf(21, 22556, 3, 3)

/** The buttons below the player, as a watch next response describes them. */
object ActionBar {
    const val LYRICS_PANEL = "PAmusic_watch_lyrics_panel"

    fun videoId(response: ByteArray): String? = ProtoTree.bytesAt(response, LIKE_BUTTONS + LIKED_VIDEO)?.decodeToString()

    /** What the app asks for when the song starts while a lyrics panel is open. */
    fun lyricsUpdateParams(response: ByteArray): String? = ProtoTree.bytesAt(response, OPEN_PANEL_UPDATE)?.decodeToString()

    /** Shows [dislikes] beside the likes, because the app draws the dislike button without text. */
    fun withDislikes(response: ByteArray, dislikes: String): ByteArray =
        ProtoTree.rewriteAt(response, LIKE_BUTTONS) { states ->
            Proto.rewriteLength(states) { _, button ->
                ProtoTree.rewriteAt(button, listOf(BUTTON, BUTTON_TITLE)) { "${it.decodeToString()} / $dislikes".encodeToByteArray() }
            }
        }

    /**
     * Lets the lyrics button of a song without lyrics open the lyrics panel for [panelParams], and puts it where songs with
     * lyrics have it. Null when the button already works.
     */
    fun withLyrics(response: ByteArray, panelParams: String): ByteArray? {
        val bar = ProtoTree.bytesAt(response, ACTION_BAR) ?: return null
        val buttons = Proto.fields(bar).filter { it.number == BUTTONS }.mapNotNull { it.bytes }
        val disabled = buttons.indexOfFirst(::isDisabledLyrics).takeIf { it > 0 } ?: return null
        val lyrics = ProtoTree.rewriteAt(buttons[disabled], listOf(BUTTON_ELEMENT, BUTTON)) { opensLyrics(it, panelParams) }
        val ordered = buttons.toMutableList().apply { removeAt(disabled); add(1, lyrics) }.iterator()
        return ProtoTree.rewriteAt(response, ACTION_BAR) {
            Proto.rewriteLength(it) { number, value -> if (number == BUTTONS) ordered.next() else value }
        }
    }

    private fun isDisabledLyrics(entry: ByteArray): Boolean {
        val button = ProtoTree.bytesAt(entry, listOf(BUTTON_ELEMENT, BUTTON)) ?: return false
        return LYRICS_ICON in Proto.string(button, BUTTON_ICON).orEmpty() && Proto.bytes(button, BUTTON_TAP) == null
    }

    private fun opensLyrics(button: ByteArray, panelParams: String): ByteArray {
        val tap = Proto.Writer().message(COMMAND) { message(OPEN_PANEL, openLyricsPanel(panelParams)) }.toByteArray()
        val enabled = Proto.rewriteNumber(button, BUTTON_STATE) { 1 }
        return Proto.replace(enabled, mapOf(BUTTON_TAP to tap, BUTTON_DISABLED_TAP to null))
    }

    private fun openLyricsPanel(params: String): Proto.Writer =
        Proto.Writer()
            .message(10, lyricsPanelId())
            .message(11) {
                message(1) {
                    message(PANEL) {
                        number(5, 95102).number(6, 1).number(13, 1).number(15, 1).message(18, lyricsPanelId()).number(20, 1)
                        number(21, 4).number(21, 1).number(35, 1).number(37, 4)
                        string(41, "EjtZVE1fV0FUQ0hfUEFHRV9FTkdBR0VNRU5UX1BBTkVMX0JBQ0tHUk9VTkRfQ09MT1JfRU5USVRZX0tFWSD9AygB").number(52, 1)
                    }
                }
                string(3, params).number(4, 1)
            }

    private fun lyricsPanelId() = Proto.Writer().number(1, 1).string(3, LYRICS_PANEL)
}
