// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.core

import app.reseam.patch.FieldTarget
import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

private val drawerState = klass("drawerState") { strings("DrawerState(accounts=") }

/** Maps the drawer's state to the items it shows, leaving out the null ones. */
val drawerItems = method("drawerItems") {
    name("invoke")
    accesses { owner(drawerState.descriptor) }
    calls { name("listOfNotNull") }
}

/** Opens the screen of a drawer item. */
val openDrawerItem = method("openDrawerItem") {
    strings("#NewXAndroidFeedback", "creators/studio")
    paramCount(1)
}

// X names an item by comparing it with each item object, just before loading that item's title.
fun PatchRuntime.drawerLabel(): MethodTarget {
    val settingsTitle = stringId("drawer_settings_title")
    return method("drawerLabel") {
        literals(settingsTitle)
        returns(Type.String)
    }
}

/** The object of the drawer item titled @string/[title]. */
fun PatchRuntime.drawerItem(title: String): FieldTarget {
    val titleId = stringId(title)
    return drawerLabel().point { literal(titleId) }.previous { opcode(Opcode.SGET_OBJECT) }.field("drawerItem:$title")
}

fun PatchRuntime.drawerIcon(): MethodTarget {
    val label = drawerLabel()
    return method("drawerIcon") {
        param(0, label.parameterTypes[0])
        returns(xIcon.descriptor)
    }
}
