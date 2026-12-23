// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.core

import app.reseam.patch.Type
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patches.youtubemusic.layout.menuRow

private val menuSheet = klass("menu sheet") { strings("MUSIC_MENU_BOTTOM_SHEET_FRAGMENT_TAG") }

// Builds the items a menu sheet shows from the menu renderer, for the object the menu is about.
internal val menuItems = method("menu items") {
    inClass(menuSheet)
    returns(Type.List)
    paramCount(2)
    param(1, Type.Object)
}

internal val menuRowClick = method("menu row click") {
    inClass(menuRow)
    name("onClick")
    params(Type.View)
}

internal val menuRowItem = menuRowClick.point("menu row item") { opcode(Opcode.IGET_OBJECT) }.field("menu row item field")

internal val menuItem = classTarget("menu item") {
    bytecode.findClass(menuRowItem.type) ?: error("The menu item class is missing")
}
