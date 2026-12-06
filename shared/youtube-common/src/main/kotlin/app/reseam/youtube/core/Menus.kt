// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.core

/** The menus a ⋮ opens: the command, its renderer and the renderer's items. */
object Menus {
    const val RENDERER = 66439850
    /** Where a ⋮ command holds its menu's renderer. */
    val COMMAND_RENDERER = listOf(98150882, 1, RENDERER)
    const val ITEMS = 1
    const val SERVICE_ITEM = 66441155
    const val NAVIGATION_ITEM = 66441108
    const val ITEM_TEXT = 1
    const val ITEM_ICON = 2
    const val ITEM_COMMAND = 3
    private const val TEXT_RUNS = 1
    private const val RUN_TEXT = 1
    private const val ICON_TYPE = 1

    /** Save to device follows every Download item, which therefore keeps the placeholder it shows while loading. */
    @Volatile var saveFollowsDownload = false

    /** An item's text, as one run. */
    fun text(value: String): ByteArray =
        Proto.Writer().message(TEXT_RUNS, Proto.Writer().string(RUN_TEXT, value)).toByteArray()

    /** An item's icon, one of the icons YouTube draws by type. */
    fun icon(type: Long): ByteArray = Proto.Writer().number(ICON_TYPE, type).toByteArray()
}
