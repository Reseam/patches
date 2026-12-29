// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object ExploreSettings : SettingsGroup(XStrings, X_KEYS) {
    val hideGrokStories by toggle(default = false, icon = Vector.lucide("sparkles"))
    val hideExploreTrends by toggle(default = false, icon = Vector.lucide("trending-up"))
    val hideSportsScores by toggle(default = false, icon = Vector.lucide("trophy"))
    val hideExplorePosts by toggle(default = false, icon = Vector.lucide("layout-list"))
    val hideTrendingTab by toggle(default = false, icon = Vector.lucide("flame"))
    val hideNewsTab by toggle(default = false, icon = Vector.lucide("newspaper"))
    val hideSportsTab by toggle(default = false, icon = Vector.lucide("trophy"))
    val hideEntertainmentTab by toggle(default = false, icon = Vector.lucide("popcorn"))
    val showEntertainmentTab by toggle(default = false, icon = Vector.lucide("clapperboard"))
}
