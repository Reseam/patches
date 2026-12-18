// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ProfileMedia")

package app.reseam.x.profile

import app.reseam.runtime.Export
import app.reseam.x.settings.ProfileSettings

@Export
fun initialSubTab(subTabs: List<Enum<*>>, initial: Enum<*>): Enum<*> {
    val chosen = ProfileSettings.defaultMediaTab.value
    return subTabs.firstOrNull { it.name.equals(chosen, ignoreCase = true) } ?: initial
}
