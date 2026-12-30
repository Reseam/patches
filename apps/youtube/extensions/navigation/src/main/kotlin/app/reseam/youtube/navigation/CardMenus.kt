// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.navigation

import android.view.View
import app.reseam.runtime.Export
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Menus
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.core.Videos
import app.reseam.youtube.core.bytes
import app.reseam.youtube.core.number
import app.reseam.youtube.core.showToast
import app.reseam.youtube.settings.YouTubeStrings

/** A row added to a menu. [icon] is one of the icons YouTube draws by type. */
class MenuRow(val title: String, val icon: Long, val onClick: () -> Unit)

@Export
abstract class MenuRows {
    abstract fun rowsFor(menu: CardMenu): List<MenuRow>
}

/** The menu of the video [videoId], or of the page when it is null. [commands] are those of its rows, and [button] is the ⋮. */
class CardMenu(val videoId: String?, private val commands: List<ByteArray>, val button: View?) {
    /** The channel one of its rows opens. */
    val channelId: String?
        get() = commands.firstNotNullOfOrNull { command ->
            Proto.bytes(command, Endpoints.BROWSE)?.let { Proto.string(it, Endpoints.BROWSE_ID) }?.takeIf { it.startsWith(BrowsePage.CHANNEL_PREFIX) }
        }
}

/** Asks YouTube for the channel of [videoId] for a row that was tapped, and says so when there is none. */
fun findChannel(videoId: String, found: (String) -> Unit) =
    Videos.channelId(videoId) { channelId -> if (channelId == null) showToast(YouTubeStrings.channelNotFound) else found(channelId) }

object CardMenus {
    private const val PLAYLIST_ACTION = 2
    private const val ADDED_VIDEO = 2
    // Names our rows among the menu's items. The app keeps fields it does not know.
    private const val ROW = 500_000_001
    private const val BUTTON = "com.google.android.libraries.youtube.rendering.elements.sender_view"

    private val sources = mutableListOf<MenuRows>()
    // One menu shows at a time.
    @Volatile private var rows = emptyList<MenuRow>()

    @Export
    @JvmStatic
    fun register(source: MenuRows) {
        sources += source
    }

    /** The command of a ⋮ with our rows in its menu, or null when it gets none. */
    @Export
    @JvmStatic
    fun commandWithRows(command: ByteArray, arguments: Map<*, *>?): ByteArray? {
        val renderer = ProtoTree.bytesAt(command, Menus.COMMAND_RENDERER) ?: return null
        val withRows = withRows(renderer, arguments?.get(BUTTON) as? View) ?: return null
        return ProtoTree.rewriteAt(command, Menus.COMMAND_RENDERER) { withRows }
    }

    /** The [renderer] of a menu with our rows, or null when it gets none. */
    @Export
    @JvmStatic
    fun withRows(renderer: ByteArray, button: View?): ByteArray? {
        val commands = Proto.fields(renderer).filter { it.number == Menus.ITEMS }.mapNotNull { item -> item.bytes?.let(::commandOf) }
        val menu = CardMenu(commands.firstNotNullOfOrNull(::savedVideo), commands, button)
        rows = sources.flatMap { it.rowsFor(menu) }
        if (rows.isEmpty()) return null
        return renderer + rows.foldIndexed(Proto.Writer()) { index, items, row -> items.message(Menus.ITEMS) { item(row, index) } }.toByteArray()
    }

    @Export
    @JvmStatic
    fun onClick(item: ByteArray) {
        val index = Proto.bytes(item, Menus.SERVICE_ITEM)?.let { Proto.fields(it).number(ROW) } ?: return
        rows[index.toInt()].onClick()
    }

    private fun Proto.Writer.item(row: MenuRow, index: Int) =
        message(Menus.SERVICE_ITEM) {
            bytes(Menus.ITEM_TEXT, Menus.text(row.title))
            bytes(Menus.ITEM_ICON, Menus.icon(row.icon))
            number(ROW, index.toLong())
        }

    private fun commandOf(item: ByteArray): ByteArray? =
        Proto.fields(item).firstNotNullOfOrNull { it.bytes }?.let { Proto.bytes(it, Menus.ITEM_COMMAND) }

    // Every video's menu has Save to Watch later.
    private fun savedVideo(command: ByteArray): String? =
        ProtoTree.bytesAt(command, listOf(Endpoints.PLAYLIST_EDIT, PLAYLIST_ACTION, ADDED_VIDEO))?.decodeToString()
}
