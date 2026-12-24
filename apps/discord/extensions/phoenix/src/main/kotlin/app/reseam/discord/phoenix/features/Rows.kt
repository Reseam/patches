// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.bridge.Gate
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.ViewMatch
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.borderColor
import app.reseam.discord.phoenix.ui.borderSides
import app.reseam.discord.phoenix.ui.borderWidth
import app.reseam.discord.phoenix.ui.hidden
import app.reseam.discord.phoenix.ui.radius
import app.reseam.discord.phoenix.ui.radiusBottomLeft
import app.reseam.discord.phoenix.ui.radiusBottomRight
import app.reseam.discord.phoenix.ui.radiusTopLeft
import app.reseam.discord.phoenix.ui.radiusTopRight
import app.reseam.discord.phoenix.ui.role
import app.reseam.discord.phoenix.ui.view
import java.util.concurrent.ConcurrentHashMap

// Discord's grouped lists, in settings, sheets and menus. A row has a role and holds an optional icon,
// a column of a title and an optional subtitle, then what trails it, such as a switch. Rows are
// separated by a view between them or by their bottom border, and the last rounds the list's corners.
internal val ROW = view { has(View::role, "button") }
internal val SWITCH_ROW = view { has(View::role, "switch") }
internal val ROW_TITLE = view { matching(TEXT); first() }
internal val ROW_SUBTITLE = view { matching(TEXT); follows(TEXT) }
internal val ROW_TRAILING = view { last(); follows(view { child(TEXT) }) }

// A row of Discord's settings, by the icon it starts with, since its id is its translated label. A badge after the
// title can hold another row's icon.
internal fun settingsRow(icon: ViewMatch) = view {
    matching(ROW)
    within(view { accessibilityId("settings-phone") })
    has({ row -> row.find(icon)?.let { it.id == row.find(IMAGE)?.id } }, true)
}

private val hiddenRows = ConcurrentHashMap<ViewMatch, Gate>()

// Whether this list hides every row from [first] on.
private fun View.hidesRowsFrom(first: View?): Boolean {
    val hiddenIds = hiddenRows.filterValues(Gate::enabled).keys.flatMap(::findAll).mapTo(HashSet()) { it.id }
    return generateSequence(first) { it.next }.filter { it.role == "button" }.all { it.id in hiddenIds }
}

// A row goes with the separator after it, and a separator goes once every row after it is hidden, so the
// list's new last row shows none. A list left without rows goes, with its section when it has a header.
internal fun hideRow(row: ViewMatch, gate: Gate) {
    hiddenRows[row] = gate
    val list = view { child(row) }
    Views.hide(row)
    Views.hide(view { follows(row) })
    Views.edit(view { precedes(row) }) { if (parent?.hidesRowsFrom(next) == true) hidden = true }
    Views.edit(list) { if (hidesRowsFrom(children.firstOrNull())) hidden = true }
    Views.edit(view { child(view { matching(TEXT); precedes(list) }) }) {
        if (find(list)?.run { hidesRowsFrom(children.firstOrNull()) } == true) hidden = true
    }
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

// Styles this row as one with another before it: square top corners.
internal fun View.followingRow() {
    radiusTopLeft = 0f
    radiusTopRight = 0f
}
