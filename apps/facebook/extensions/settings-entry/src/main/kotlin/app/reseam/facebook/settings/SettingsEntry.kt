// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SettingsEntry")

package app.reseam.facebook.settings

import android.content.Context
import android.view.View
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.identifier
import app.reseam.runtime.Export
import com.google.common.collect.ImmutableList

private const val TITLE = "Reseam Settings"

// Facebook's row ids are positive hashes of the bookmark.
private const val ROW_ID = -1L

private var glyph = 0
private var colorIcon = 0
private var row: Any? = null

@Export
fun init(context: Context) {
    glyph = context.identifier("fb_ic_list_gear_24", "drawable")
    colorIcon = context.identifier("facebook_color_icons_2_0_settings_manage_app_36", "drawable")
}

@Export
external fun newRow(title: CharSequence, url: String, iconUrl: String?, glyph: Int, colorIcon: Int, id: Long): Any

@Export
fun withRow(rows: ImmutableList<Any?>): ImmutableList<Any?> {
    val row = row ?: newRow(TITLE, "", null, glyph, colorIcon, ROW_ID).also { row = it }
    return ImmutableList.copyOf(rows + row)
}

@Export
fun isRow(item: Any?): Boolean = item != null && item === row

@Export
fun open() {
    ReseamPatches.bundle().openSettings()
}

// The wordmark starts disabled and only some layouts enable it for taps.
@Export
fun attachLogo(logo: View) {
    logo.isEnabled = true
    logo.setOnLongClickListener {
        open()
        true
    }
}
