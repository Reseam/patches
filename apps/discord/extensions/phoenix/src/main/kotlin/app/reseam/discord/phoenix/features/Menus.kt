// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Menus")

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.bridge.Gate
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.view
import app.reseam.runtime.Export

@Export
fun hideMessageAction(gate: Gate, action: String) = gate {
    hideRow(view { accessibilityId(MessageAction.id(action)) }, gate)
}

// The bar of the composer's upload menu, the one holding Files.
private val UPLOAD_BAR = view { child(view { on("press"); contains(icon("ic_mana_attachment")) }) }

@Export
fun hideUploadMenuItem(gate: Gate, iconName: String) = gate {
    Views.hide(view { on("press"); contains(icon(iconName)); within(UPLOAD_BAR) })
}

// Settings rows by Discord's key for them. What's New, in a list of its own, shows the icon of Acknowledgements,
// which ends the Support list.
private val INFO_ROW = settingsRow(icon("ic_mana_circle_information"))
private val SETTINGS_ROWS = mapOf(
    "FAMILY_CENTER" to settingsRow(icon("ic_mana_group")),
    "CLIPS" to settingsRow(icon("ic_mana_clips")),
    "SCAN_QR_CODE" to settingsRow(icon("ic_mana_qr_code")),
    "SUPPORT" to settingsRow(icon("ic_mana_circle_question")),
    "ACKNOWLEDGEMENTS" to view { matching(INFO_ROW); follows(view {}) },
    "CHANGE_LOG" to view { matching(INFO_ROW); first() },
)

@Export
fun hideSettingsRow(gate: Gate, key: String) = gate { hideRow(SETTINGS_ROWS.getValue(key), gate) }
