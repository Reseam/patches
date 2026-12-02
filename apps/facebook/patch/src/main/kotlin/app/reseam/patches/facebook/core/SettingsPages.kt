// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.core

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.patch.settings.SettingsPage
import app.reseam.patch.settings.Vector

internal object FacebookSettingsPages {
    val Home = SettingsPage("home", FacebookStrings.pageHome, order = 0, summary = FacebookStrings.pageHomeSummary, icon = Vector.lucide("house"))
    val Video = SettingsPage("video", FacebookStrings.pageVideo, order = 10, summary = FacebookStrings.pageVideoSummary, icon = Vector.lucide("clapperboard"))
    val Chats = SettingsPage("chats", FacebookStrings.pageChats, order = 20, summary = FacebookStrings.pageChatsSummary, icon = Vector.lucide("message-circle"))
    val Profile = SettingsPage("profile", FacebookStrings.pageProfile, order = 30, summary = FacebookStrings.pageProfileSummary, icon = Vector.lucide("user-round"))
    val Sharing = SettingsPage("sharing", FacebookStrings.pageSharing, order = 40, summary = FacebookStrings.pageSharingSummary, icon = Vector.lucide("message-square"))
    val Navigation = SettingsPage("navigation", FacebookStrings.pageNavigation, order = 50, summary = FacebookStrings.pageNavigationSummary, icon = Vector.lucide("panel-bottom"))
    val Ads = SettingsPage("ads", FacebookStrings.pageAds, order = 60, summary = FacebookStrings.pageAdsSummary, icon = Vector.lucide("megaphone-off"))
    val Appearance = SettingsPage("appearance", FacebookStrings.pageAppearance, order = 70, summary = FacebookStrings.pageAppearanceSummary, icon = Vector.lucide("palette"))
    val Privacy = SettingsPage("privacy", FacebookStrings.pagePrivacy, order = 80, summary = FacebookStrings.pagePrivacySummary, icon = Vector.lucide("shield"))
    val Advanced = SettingsPage("advanced", FacebookStrings.pageAdvanced, order = 90, summary = FacebookStrings.pageAdvancedSummary, icon = Vector.lucide("sliders-horizontal"))
}
