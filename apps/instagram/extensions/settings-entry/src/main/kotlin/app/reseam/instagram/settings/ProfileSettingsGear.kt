// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ProfileSettingsGear")

package app.reseam.instagram.settings

import android.content.res.ColorStateList
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.identifier
import app.reseam.bundle.themeColor
import app.reseam.runtime.Export

private const val ICON = "instagram_settings_outline_24"
private const val ICON_COLOR = "igds_color_primary_icon"

/** Whether a profile's top bar took the gear. Until one did, the button under the profile stays. */
internal var gearPlaced = false
    private set

/** Instagram empties both ends of the bar before it fills them, so each fill needs the gear again. */
@Export
fun addToFilledBar(start: ViewGroup, end: ViewGroup) {
    val marker = start.context.identifier(OWN_PROFILE_MARKER, "id")
    if (listOf(start, end).none { it.findViewById<View>(marker) != null }) return
    end.getChildAt(end.childCount - 1)?.let(::addBeside)
}

@Export
fun addBeside(menuButton: View) {
    val bar = menuButton.parent as ViewGroup
    val gear = ImageView(menuButton.context).apply {
        setImageDrawable(context.getDrawable(context.identifier(ICON, "drawable")))
        imageTintList = ColorStateList.valueOf(context.themeColor(ICON_COLOR))
        contentDescription = RESEAM_SETTINGS
        scaleType = ImageView.ScaleType.CENTER
        setPaddingRelative(menuButton.paddingStart, menuButton.paddingTop, menuButton.paddingEnd, menuButton.paddingBottom)
        setOnClickListener { ReseamPatches.bundle().openSettings() }
    }
    bar.addView(gear, bar.indexOfChild(menuButton), LinearLayout.LayoutParams(menuButton.layoutParams as LinearLayout.LayoutParams))
    gearPlaced = true
}
