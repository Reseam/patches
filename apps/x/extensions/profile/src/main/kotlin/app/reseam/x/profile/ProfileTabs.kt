// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ProfileTabs")

package app.reseam.x.profile

import app.reseam.runtime.Export
import app.reseam.x.settings.ProfileSettings

private val hideToggles =
    mapOf(
        "Replies" to ProfileSettings.hideRepliesTab,
        "Highlights" to ProfileSettings.hideHighlightsTab,
        "Articles" to ProfileSettings.hideArticlesTab,
        "Media" to ProfileSettings.hideMediaTab,
        "Photos" to ProfileSettings.hideMediaTab,
        "Videos" to ProfileSettings.hideMediaTab,
        "Reposts" to ProfileSettings.hideRepostsTab,
        "AffiliatedUsers" to ProfileSettings.hideAffiliatesTab,
        "SuperFollowers" to ProfileSettings.hideSubscriptionsTab,
        "Favorites" to ProfileSettings.hideLikesTab,
    )

@Export external fun subTab(tab: Any): Enum<*>

@Export
fun visible(tabs: Array<Any?>): Array<Any> =
    tabs.filterNotNull().filterNot { hideToggles[subTab(it).name]?.value == true }.toTypedArray()
