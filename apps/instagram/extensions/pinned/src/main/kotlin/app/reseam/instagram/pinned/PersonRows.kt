// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.pinned

import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import app.reseam.bundle.lucideIcon
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.runtime.ui.Icons
import app.reseam.runtime.ui.ListItem
import app.reseam.runtime.ui.Ui

private const val PHOTO_DP = 40f

private val arrowUp = checkNotNull(lucideIcon("M 5 12 L 12 5 L 19 12", "M 12 19 L 12 5"))

internal class PersonRows(private val ui: Ui) {
    fun pinned(person: PinnedPerson, moveUp: (() -> Unit)?, unpin: () -> Unit): ListItem {
        val buttons = LinearLayout(ui.context)
        moveUp?.let { move ->
            buttons.addView(ui.iconButton(arrowUp, ui.colors.onSurfaceVariant, InstagramStrings.moveUp(person.username)) { move() })
        }
        buttons.addView(ui.iconButton(Icons.CLOSE, ui.colors.onSurfaceVariant, InstagramStrings.unpin(person.username)) { unpin() })
        return row(person, null).trailing(buttons)
    }

    fun found(found: FoundPerson, enabled: Boolean, pin: () -> Unit): ListItem =
        row(found.person, found.name)
            .trailing(ui.iconButton(Icons.PLUS, ui.colors.onSurfaceVariant, InstagramStrings.pin(found.person.username)) { pin() })
            .onClick { pin() }
            .apply { isEnabled = enabled }

    private fun row(person: PinnedPerson, name: String?): ListItem {
        val size = ui.px(PHOTO_DP)
        val photo = ImageView(ui.context).apply {
            setImageDrawable(avatar(ui.context, person.picture, size, 0))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        return ui.listItem(person.username).supporting(name).apply {
            addView(photo, 0, LinearLayout.LayoutParams(size, size).apply { marginEnd = ui.px(EDGE_DP) })
        }
    }
}
