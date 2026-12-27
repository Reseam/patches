// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ProfileMedia")

package app.reseam.x.profile

import app.reseam.runtime.Export
import app.reseam.x.settings.ProfileSettings

private var newTimeline: Any? = null

@Export fun withView(menu: List<Any>, view: Any): List<Any> = menu + view

@Export
fun keepTimeline(timeline: Any) {
    newTimeline = timeline
}

@Export
fun timeline(timelines: MutableMap<Any, Any>, key: Any): Any =
    timelines.getOrPut(key) { checkNotNull(newTimeline).also { newTimeline = null } }

@Export
fun initialSubTab(subTabs: List<Enum<*>>, initial: Enum<*>): Enum<*> {
    val chosen = ProfileSettings.defaultMediaTab.value
    return subTabs.firstOrNull { it.name.equals(chosen, ignoreCase = true) } ?: initial
}
