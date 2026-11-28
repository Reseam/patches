// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.core

import app.reseam.patch.klass
import app.reseam.patch.method

private val drawerState = klass("drawerState") { strings("DrawerState(accounts=") }

/** Maps the drawer's state to the items it shows, leaving out the null ones. */
val drawerItems = method("drawerItems") {
    name("invoke")
    accesses { owner(drawerState.descriptor) }
    calls { name("listOfNotNull") }
}
