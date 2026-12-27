// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ProfileMenu")

package app.reseam.x.profile

import app.reseam.runtime.Export
import app.reseam.runtime.ToggleValue
import app.reseam.x.settings.ProfileSettings
import app.reseam.x.settings.XStrings
import java.util.Collections
import java.util.WeakHashMap

private val MEDIA_TABS = setOf("USER_PROFILE_MEDIA", "USER_PROFILE_PHOTOS", "USER_PROFILE_VIDEOS")

private val mediaTimelines: MutableSet<Any> = Collections.newSetFromMap(WeakHashMap())
private var buttons = emptyList<Button>()

/** An item with the event of [other], since X's items can't do without one. */
@Export external fun newItem(label: String, icon: Int, other: Any): Any

/** A copy of [row] that toggles [button]. */
@Export external fun newRow(label: String, icon: Int, button: Any, row: Any): Any

/** The button that [row] toggles, or null for X's own rows. */
@Export external fun buttonOf(row: Any): Any?

@Export external fun refresh(timeline: Any)

private class Button(
    val setting: ToggleValue,
    private val shownIcon: Int,
    private val hiddenIcon: Int,
    private val hideLabel: () -> String,
    private val showLabel: () -> String,
) {
    private val label get() = if (setting.value) showLabel() else hideLabel()
    private val icon get() = if (setting.value) hiddenIcon else shownIcon

    var item: Any? = null
        private set

    fun itemLike(other: Any): Any = item ?: newItem(label, icon, other).also { item = it }

    fun rowLike(row: Any): Any = newRow(label, icon, this, row)
}

@Export
fun initMenu(repliesIcon: Int, hiddenRepliesIcon: Int, gifsIcon: Int, hiddenGifsIcon: Int) {
    buttons = listOf(
        Button(
            ProfileSettings.hideMediaReplies,
            repliesIcon,
            hiddenRepliesIcon,
            hideLabel = { XStrings.hideMediaReplies },
            showLabel = { XStrings.showMediaReplies },
        ),
        Button(
            ProfileSettings.hideMediaGifs,
            gifsIcon,
            hiddenGifsIcon,
            hideLabel = { XStrings.hideMediaGifs },
            showLabel = { XStrings.showMediaGifs },
        ),
    )
}

@Export
fun trackMedia(timeline: Any, kind: Enum<*>) {
    if (kind.name in MEDIA_TABS) mediaTimelines += timeline
}

/** The [items] of a menu with the buttons at the end. X also copies menus that already have them. */
@Export
fun withButtons(items: List<Any>): List<Any> {
    val own = items.filter { item -> buttons.none { it.item === item } }
    val other = own.firstOrNull() ?: return items
    return own + buttons.map { it.itemLike(other) }
}

/** The [row] X made of [item], which toggles if it is a button. */
@Export fun rowOf(item: Any, row: Any): Any = buttons.find { it.item === item }?.rowLike(row) ?: row

/** X keeps the rows of a menu, so the buttons get their current label and icon each time it opens. */
@Export fun upToDate(rows: List<Any>): List<Any> = rows.map { row -> (buttonOf(row) as? Button)?.rowLike(row) ?: row }

@Export
fun toggle(button: Any) {
    val setting = (button as Button).setting
    setting.value = !setting.value
    mediaTimelines.toList().forEach(::refresh)
}
