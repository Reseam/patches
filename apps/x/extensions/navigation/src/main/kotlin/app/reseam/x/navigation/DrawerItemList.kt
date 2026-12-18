// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("DrawerItemList")

package app.reseam.x.navigation

import android.app.Activity
import app.reseam.bundle.ReseamPatches
import app.reseam.runtime.Export
import app.reseam.x.settings.XStrings

private val WORD_START = Regex("(?<=[a-z])(?=[A-Z])")

/** The drawer items no switch names, such as ones X adds later, each with a switch to hide it. */
@Export
fun open(activity: Activity) {
    val ui = ReseamPatches.bundle().ui(activity)
    val rows = otherItems().map { item ->
        val toggle = ui.switchView().apply {
            isChecked = item in hiddenItems()
            setOnCheckedChangeListener { _, hidden -> hide(item, hidden) }
        }
        ui.listItem(item.replace(WORD_START, " ")).trailing(toggle).onClick { toggle.toggle() }
    }
    ui.listScreen(XStrings.otherDrawerItems, null)
        .group(null, rows.ifEmpty { listOf(ui.listItem(XStrings.otherDrawerItemsEmpty)) })
        .show()
}
