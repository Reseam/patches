// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PageMenus")

package app.reseam.youtube.navigation

import android.view.Menu
import android.view.MenuItem

fun Menu.addRow(title: String, order: Int = Menu.NONE, onClick: (MenuItem) -> Unit): MenuItem =
    add(Menu.NONE, Menu.NONE, order, title).setOnMenuItemClickListener {
        onClick(it)
        true
    }
