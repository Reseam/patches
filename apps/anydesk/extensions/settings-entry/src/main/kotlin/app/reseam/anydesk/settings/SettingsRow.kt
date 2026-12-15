// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SettingsRow")

package app.reseam.anydesk.settings

import android.widget.ListView
import app.reseam.runtime.Export
import java.lang.ref.WeakReference

private var reseamRow = WeakReference<Any>(null)

@Export
fun remember(row: Any) {
    reseamRow = WeakReference(row)
}

@Export
fun isReseamRow(list: ListView, position: Int): Boolean = isReseam(list.getItemAtPosition(position))

@Export
fun skipReseamRows(list: ListView, position: Int): Int {
    var category = position
    while (category < list.count && isReseam(list.getItemAtPosition(category))) category++
    return if (category < list.count) category else position
}

private fun isReseam(item: Any?): Boolean = item != null && item === reseamRow.get()
