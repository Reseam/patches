// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.core

import app.reseam.patch.settings.SettingsPage
import app.reseam.patch.settings.Vector
import app.reseam.tiktok.settings.TikTokStrings

internal object TikTokSettingsPages {
    val Feed =
        SettingsPage(
            "feed",
            TikTokStrings.pageFeed,
            order = 0,
            summary = TikTokStrings.pageFeedSummary,
            icon = Vector.lucide("layout-list"),
        )
    val Video =
        SettingsPage(
            "video",
            TikTokStrings.pageVideo,
            order = 10,
            summary = TikTokStrings.pageVideoSummary,
            icon = Vector.lucide("clapperboard"),
        )
    val Playback =
        SettingsPage(
            "playback",
            TikTokStrings.pagePlayback,
            order = 20,
            summary = TikTokStrings.pagePlaybackSummary,
            icon = Vector.lucide("play"),
        )
    val Navigation =
        SettingsPage(
            "navigation",
            TikTokStrings.pageNavigation,
            order = 25,
            summary = TikTokStrings.pageNavigationSummary,
            icon = Vector.lucide("panel-left"),
        )
    val SearchAndApp =
        SettingsPage(
            "search_and_app",
            TikTokStrings.pageSearchAndApp,
            order = 30,
            summary = TikTokStrings.pageSearchAndAppSummary,
            icon = Vector.lucide("layout-dashboard"),
        )
    val Inbox =
        SettingsPage(
            "inbox",
            TikTokStrings.pageInbox,
            order = 40,
            summary = TikTokStrings.pageInboxSummary,
            icon = Vector.lucide("inbox"),
        )
    val Downloads =
        SettingsPage(
            "downloads",
            TikTokStrings.pageDownloads,
            order = 50,
            summary = TikTokStrings.pageDownloadsSummary,
            icon = Vector.lucide("download"),
        )
    val Privacy =
        SettingsPage(
            "privacy",
            TikTokStrings.pagePrivacy,
            order = 60,
            summary = TikTokStrings.pagePrivacySummary,
            icon = Vector.lucide("shield"),
        )
    val Advanced =
        SettingsPage(
            "advanced",
            TikTokStrings.pageAdvanced,
            order = 70,
            summary = TikTokStrings.pageAdvancedSummary,
            icon = Vector.lucide("sliders-horizontal"),
        )
}
