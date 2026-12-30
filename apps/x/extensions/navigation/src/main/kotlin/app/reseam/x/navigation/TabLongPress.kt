// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("TabLongPress")

package app.reseam.x.navigation

import app.reseam.runtime.Export
import app.reseam.x.settings.NavigationSettings

private val toggles = mapOf(
    "HOME" to NavigationSettings.disableHomeLongPress,
    "EXPLORE" to NavigationSettings.disableExploreLongPress,
    "DM" to NavigationSettings.disableMessagesLongPress,
)

/** What a long press on each tab opens, without the tabs the user turned it off for. */
@Export
fun enabled(actions: Map<Enum<*>, Any>): Map<Enum<*>, Any> = actions.filterKeys { toggles[it.name]?.value != true }
