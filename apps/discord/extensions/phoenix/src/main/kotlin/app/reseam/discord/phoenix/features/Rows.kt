// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.ViewMatch
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.borderColor
import app.reseam.discord.phoenix.ui.borderSides
import app.reseam.discord.phoenix.ui.borderWidth
import app.reseam.discord.phoenix.ui.radius
import app.reseam.discord.phoenix.ui.radiusBottomLeft
import app.reseam.discord.phoenix.ui.radiusBottomRight
import app.reseam.discord.phoenix.ui.role
import app.reseam.discord.phoenix.ui.view

// Discord's grouped lists, in settings, sheets and menus. A row has a role and holds an optional icon,
// a column of a title and an optional subtitle, then what trails it, such as a switch. Rows are
// separated by a view between them or by their bottom border, and the last rounds the list's corners.
internal val ROW = view { has(View::role, "button") }
internal val SWITCH_ROW = view { has(View::role, "switch") }
internal val ROW_TITLE = view { matching(TEXT); first() }
internal val ROW_SUBTITLE = view { matching(TEXT); follows(TEXT) }
internal val ROW_TRAILING = view { last(); follows(view { child(TEXT) }) }

// A row of Discord's settings, by the icon it shows, since its id is its translated label.
internal fun settingsRow(icon: ViewMatch) = view { matching(ROW); contains(icon); within(view { accessibilityId("settings-phone") }) }

// A row goes with the separator after it, or the one before it when it is the last.
internal fun hideRow(row: ViewMatch) {
    Views.hide(row)
    Views.hide(view { follows(row) })
    Views.hide(view { precedes(view { matching(row); last() }) })
}

// Styles this row as its list's last: no separator, and the list's rounded bottom corners.
internal fun View.lastRow() {
    val corner = ancestors.firstNotNullOf { it.radius }
    borderWidth = 0f
    radiusBottomLeft = corner
    radiusBottomRight = corner
}

// Styles this row as one with another after it: [like]'s separator, and square bottom corners.
internal fun View.innerRow(like: View) {
    borderSides = like.borderSides
    borderColor = like.borderColor
    borderWidth = like.borderWidth
    radiusBottomLeft = 0f
    radiusBottomRight = 0f
}
