// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.shorts

import app.reseam.runtime.Export
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.litho.Filter
import app.reseam.youtube.settings.ShortsSettings
import app.reseam.youtube.settings.YouTubeStrings

private const val ICON_STYLE = 35
private const val TINTED_ICON = 3
private const val ICON_NAME = 2
private const val ICON_COLOR = 3
private const val WHITE = 0xFFFFFFFFL
private const val COMMAND = 4
private const val ACCESSIBILITY_TEXT = 5
private const val SET_CLEAR_SCREEN = 2011
private const val CLEAR_SCREEN_STATE = 1
private const val ON = 2L

@Export
class ClearScreenButtonFilter : Filter() {
    init {
        addTreeRewrite(OVERLAY_TREE) { tree -> if (ShortsSettings.clearScreenButton.value) withClearScreen(tree) else tree }
    }
}

private fun withClearScreen(tree: ByteArray): ByteArray =
    ProtoTree.rewriteAt(tree, OVERLAY + ACTION_BAR) { buttons ->
        Proto.Writer().message(ENTRIES) { message(BUTTON) { clearScreen() } }.toByteArray() + buttons
    }

private fun Proto.Writer.clearScreen() {
    message(ICON_STYLE) {
        message(TINTED_ICON) {
            string(ICON_NAME, "yt_outline_experimental_player_full_enter_alt_black_24")
            number(ICON_COLOR, WHITE)
        }
    }
    message(COMMAND) { message(Endpoints.COMMAND) { message(SET_CLEAR_SCREEN) { number(CLEAR_SCREEN_STATE, ON) } } }
    string(ACCESSIBILITY_TEXT, YouTubeStrings.clearScreen)
}
