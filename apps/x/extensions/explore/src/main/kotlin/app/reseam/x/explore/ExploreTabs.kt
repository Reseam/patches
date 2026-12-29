// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ExploreTabs")

package app.reseam.x.explore

import android.app.Application
import app.reseam.runtime.Export
import app.reseam.x.settings.ExploreSettings

private const val EXPLORE_HOME = "for_you"
private const val ENTERTAINMENT = "entertainment"
private const val ENTERTAINMENT_TIMELINE = "VGltZWxpbmU6DAC2CwABAAAADWVudGVydGFpbm1lbnQAAA=="

private val hideToggles =
    mapOf(
        "trending" to ExploreSettings.hideTrendingTab,
        "news" to ExploreSettings.hideNewsTab,
        "sports" to ExploreSettings.hideSportsTab,
        "entertainment" to ExploreSettings.hideEntertainmentTab,
    )

@Export external fun segmentedTimelineId(tab: Any): String?

@Export external fun newTab(title: String, id: String, timelineId: String): Any

private lateinit var app: Application
private var entertainmentTitle = 0

@Export
fun init(application: Application, titleResource: Int) {
    app = application
    entertainmentTitle = titleResource
}

// Explore's tab ids are bare (trending, news); other URP pages namespace theirs (followers:screen_name:…).
@Export
fun visible(tabs: List<Any>): List<Any> = withEntertainment(tabs).filterNot { hideToggles[segmentedTimelineId(it)]?.value == true }

private fun withEntertainment(tabs: List<Any>): List<Any> {
    val ids = tabs.map(::segmentedTimelineId)
    if (!ExploreSettings.showEntertainmentTab.value || EXPLORE_HOME !in ids || ENTERTAINMENT in ids) return tabs
    return tabs + newTab(app.getString(entertainmentTitle), ENTERTAINMENT, ENTERTAINMENT_TIMELINE)
}
