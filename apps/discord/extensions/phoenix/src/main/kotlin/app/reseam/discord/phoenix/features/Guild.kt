// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Guild")

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.bridge.Gate
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilityId
import app.reseam.discord.phoenix.ui.accessibilityLabel
import app.reseam.discord.phoenix.ui.text
import app.reseam.discord.phoenix.ui.uri
import app.reseam.discord.phoenix.ui.view
import app.reseam.runtime.Export

private const val MARK_AS_READ = "mark-as-read"
private const val MARK_ALL = "reseam.mark-all-servers-read"
private const val MARK_ALL_LABEL = "Mark All Servers As Read"

// Every server and folder in the rail runs Discord's own Mark As Read, the action its screen reader menu offers.
@Export
fun markAllServersRead(gate: Gate) = gate {
    Views.clone(RAIL_MARK_AS_READ) {
        edit(RAIL_MARK_AS_READ) {
            accessibilityId = MARK_ALL
            accessibilityLabel = MARK_ALL_LABEL
            lastRow()
        }
        edit(IMAGE) { uri = iconUri("ic_mana_double_checkmark") }
        edit(TEXT) { text = MARK_ALL_LABEL }
    }
    // More Options is no longer the last row.
    Views.edit(RAIL_MORE_OPTIONS) { previous?.let { innerRow(it) } }
    Views.on(view { accessibilityId(MARK_ALL) }, "press") { _, _ ->
        Views.all(view { offers(MARK_AS_READ); within(RAIL) }).forEach { Views.perform(it, MARK_AS_READ) }
        Views.all(RAIL_MENU).forEach { Views.send(it, "dismiss") }
        false
    }
}

@Export
fun serverDetails(gate: Gate) = gate { ServerDetails }
