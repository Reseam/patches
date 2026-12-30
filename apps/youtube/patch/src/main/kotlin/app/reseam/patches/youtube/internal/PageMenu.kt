// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.point

internal const val MENU = "android.view.Menu"
internal const val SPARSE_ARRAY = "android.util.SparseArray"

internal val createPageMenu = method("create page menu") {
    strings("Unhandled menu item %s")
    hasParam(MENU)
    hasParam(SPARSE_ARRAY)
}

internal val pageMenuItemTitle = createPageMenu.point { invokeInterface { params(); returns(Type.CharSequence) } }.callee()
