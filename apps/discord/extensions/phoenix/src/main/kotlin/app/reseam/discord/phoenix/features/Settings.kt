// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Settings")

package app.reseam.discord.phoenix.features

import app.reseam.bundle.ReseamPatches
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilityId
import app.reseam.discord.phoenix.ui.accessibilityLabel
import app.reseam.discord.phoenix.ui.color
import app.reseam.discord.phoenix.ui.text
import app.reseam.discord.phoenix.ui.tint
import app.reseam.discord.phoenix.ui.uri
import app.reseam.discord.phoenix.ui.view
import app.reseam.runtime.Export
import app.reseam.runtime.Reseam

private const val ENTRY = "reseam.settings"
private const val TITLE = "Reseam Settings"
private val LOG_OUT = view { accessibilityId("settings.row.logout") }

@Export
fun reseamSettings() {
    // Discord's Log Out section, in the colors of the section above it.
    Views.clone(view { child(view { child(LOG_OUT) }) }) { logOut ->
        val above = logOut.previous!!.find(ROW)!!
        edit(LOG_OUT) {
            accessibilityId = ENTRY
            accessibilityLabel = TITLE
        }
        edit(IMAGE) {
            uri = iconUri("ic_mana_settings")
            tint = above.find(IMAGE)!!.tint
        }
        edit(TEXT) {
            text = TITLE
            color = above.find(TEXT)!!.color
        }
    }
    Views.on(view { accessibilityId(ENTRY) }, "press") { _, _ ->
        Reseam.bundle(ReseamPatches.NAME).openSettings()
        false
    }
}
