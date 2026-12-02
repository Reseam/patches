// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("MenuShortcuts")

package app.reseam.facebook.menu

import app.reseam.facebook.settings.MenuSettings
import app.reseam.runtime.Export
import com.facebook.graphservice.interfaces.Tree
import com.google.common.collect.ImmutableList

private val NAME = "name".hashCode()
private val URL = "url".hashCode()
private val NODE = "node".hashCode()

private fun Tree.isMetaAi(): Boolean =
    getString(NAME).equals("Meta AI", ignoreCase = true) || getString(URL)?.contains("meta_ai", ignoreCase = true) == true

// A row is either the shortcut itself or an edge holding it as its node.
@Export
fun shortcuts(rows: ImmutableList<Any?>?): ImmutableList<Any?>? {
    if (rows == null || !MenuSettings.hideMetaAiShortcut.value) return rows
    val kept = rows.filterNot { row -> row is Tree && (row.isMetaAi() || row.getTree(NODE)?.isMetaAi() == true) }
    return if (kept.size == rows.size) rows else ImmutableList.copyOf(kept)
}

@Export
fun collapsed(group: Enum<*>?, collapsed: Boolean): Boolean =
    collapsed && !(group?.name == "SETTINGS" && MenuSettings.keepSettingsExpanded.value)
