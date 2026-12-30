// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ChannelPageMenu")

package app.reseam.youtube.hidelayout

import android.util.SparseArray
import android.view.Menu
import app.reseam.runtime.Export
import app.reseam.youtube.navigation.BrowsePage
import app.reseam.youtube.navigation.addRow
import app.reseam.youtube.settings.FilterSettings

@Export
fun addToPageMenu(menu: Menu, items: SparseArray<*>) {
    if (!FilterSettings.blockChannelMenuItem.value || !menu.hasTextRows) return
    val channelId = BrowsePage.channelId ?: return
    menu.addRow(blockingTitle(channelId), order = items.size()) { row ->
        switchBlocking(channelId) { row.title = blockingTitle(channelId) }
    }
}

// Other channel pages have a button for their menu, which opens one that [BlockChannelRow] adds to.
private val Menu.hasTextRows: Boolean
    get() = (0 until size()).map(::getItem).any { it.icon == null && it.actionView == null }
