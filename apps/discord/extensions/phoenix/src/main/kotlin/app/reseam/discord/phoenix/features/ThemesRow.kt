// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.bundle.resumedActivity
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilityId
import app.reseam.discord.phoenix.ui.accessibilityLabel
import app.reseam.discord.phoenix.ui.background
import app.reseam.discord.phoenix.ui.copy
import app.reseam.discord.phoenix.ui.hidden
import app.reseam.discord.phoenix.ui.radiusBottomLeft
import app.reseam.discord.phoenix.ui.radiusBottomRight
import app.reseam.discord.phoenix.ui.role
import app.reseam.discord.phoenix.ui.text
import app.reseam.discord.phoenix.ui.view
import app.reseam.discord.settings.DiscordStrings
import app.reseam.discord.themes.openThemes

private const val THEMES = "reseam.themes"
private val THEME_ROW = view { accessibilityId("settings.appearance.theme") }
private val THEME_LIST = view { child(THEME_ROW) }

@Volatile private var rowBackground: Long? = null

// A Themes row at the end of the Theme list in Discord's Appearance settings, where the RN client has its own.
internal fun addThemesRow() {
    Views.append(THEME_LIST) { list -> list.find(THEME_ROW)!!.next?.let(::copy) }
    Views.append(THEME_LIST) { list ->
        val row = list.find(THEME_ROW)!!
        val texts = row.findAll(TEXT)
        val corner = list.lastOwnRow().radiusBottomLeft
        copy(row) {
            edit(row) {
                accessibilityId = THEMES
                accessibilityLabel = DiscordStrings.customThemes
                radiusBottomLeft = corner
                radiusBottomRight = corner
            }
            edit(texts.first()) { text = DiscordStrings.customThemes }
            texts.drop(1).forEach { value -> edit(value) { hidden = true } }
        }
    }
    Views.edit(view { has({ it.role != null }, true); within(THEME_LIST) }) {
        val list = parent!!
        if (!copied && list.find(THEME_ROW) != null && list.lastOwnRow().id == id) {
            radiusBottomLeft = 0f
            radiusBottomRight = 0f
        }
    }
    // Copies keep the colors they were made with, so a theme picked in Discord makes this one anew.
    Views.edit(THEME_ROW) {
        if (background != rowBackground) {
            rowBackground = background
            Views.refresh()
        }
    }
    Views.on(view { accessibilityId(THEMES) }, "press") { _, _ ->
        resumedActivity()?.let { activity -> activity.runOnUiThread { openThemes(activity) } }
        false
    }
}

private fun View.lastOwnRow() = children.last { !it.copied }
