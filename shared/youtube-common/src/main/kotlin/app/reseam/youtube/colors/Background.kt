// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.colors

import app.reseam.bundle.parseColor
import app.reseam.runtime.ChoiceValue
import app.reseam.runtime.ColorValue
import app.reseam.runtime.ToggleValue

private const val CUSTOM = "CUSTOM"

class Background(private val materialYou: ToggleValue, private val choice: ChoiceValue, private val custom: ColorValue, private val wallpaperColor: Int) {
    private val usesWallpaper: Boolean
        get() = hasWallpaperColors() && materialYou.value

    private val usesCustom: Boolean
        get() = choice.value == CUSTOM

    val showsChoice: Boolean
        get() = canReplaceColors() && !usesWallpaper

    val showsCustom: Boolean
        get() = showsChoice && usesCustom

    /** The value of the choice when it is one of ours, empty otherwise. */
    val preset: String
        get() = choice.value.takeUnless { usesCustom }.orEmpty()

    /** Null for the color chosen when patching. */
    val chosen: TableColor?
        get() =
            when {
                usesWallpaper -> TableColor.reference(wallpaperColor)
                usesCustom -> TableColor.argb(custom.value)
                else -> parseColor(choice.value)?.let(TableColor::argb)
            }
}
