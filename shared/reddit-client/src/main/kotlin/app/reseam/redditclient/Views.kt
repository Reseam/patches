// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Views")

package app.reseam.redditclient

import android.view.Menu
import android.view.View
import app.reseam.runtime.Export

@Export
fun hide(view: View) {
    view.visibility = View.GONE
}

// findItem, unlike removeItem, also searches submenus.
@Export
fun hideItem(menu: Menu, id: Int) {
    menu.findItem(id)?.isVisible = false
}
