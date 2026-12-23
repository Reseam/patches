// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ToolbarButtons")

package app.reseam.youtubemusic.layout

import android.view.Menu
import android.view.MenuItem
import android.view.View
import app.reseam.bundle.identifier
import app.reseam.bundle.postToMainThread
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtubemusic.settings.YouTubeMusicSettings

private val hiddenItems by lazy {
    val context = YouTubeContext.applicationContext
    mapOf(
        context.identifier("action_search", "id") to YouTubeMusicSettings.hideSearchButton,
        context.identifier("history_menu_item", "id") to YouTubeMusicSettings.hideHistoryButton,
    )
}

@Export
fun setVisible(item: MenuItem, visible: Boolean): MenuItem? {
    val hide = hiddenItems[item.itemId]
    return item.setVisible(visible && hide?.value != true)
}

/** Keeps the search button when the app makes room for the buttons the server sent, unless one of those is a search button. */
@Export
fun removeGroup(menu: Menu, group: Int) {
    val search = menu.findItem(YouTubeContext.applicationContext.identifier("action_search", "id"))
    if (!YouTubeMusicSettings.searchButton.value || search?.groupId != group) return menu.removeGroup(group)
    menu.items.filter { it.groupId == group && it != search }.forEach { menu.removeItem(it.itemId) }
    // The server's buttons are added right after this.
    postToMainThread { search.isVisible = menu.items.none { it != search && it.label == search.title?.toString() } }
}

private val Menu.items: List<MenuItem>
    get() = (0 until size()).map(::getItem)

private val MenuItem.label: String?
    get() {
        val image = actionView?.findViewById<View>(YouTubeContext.applicationContext.identifier("top_bar_menu_item_image_view", "id"))
        return (image?.contentDescription ?: title)?.toString()
    }
