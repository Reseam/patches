// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.core

import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.settings.SettingsPage
import app.reseam.patch.settings.Vector

internal object MessengerSettingsPages {
    val Chats = SettingsPage("chats", MessengerStrings.pageChats, order = 0, summary = MessengerStrings.pageChatsSummary, icon = Vector.lucide("message-circle"))
    val Conversations = SettingsPage("conversations", MessengerStrings.pageConversations, order = 10, summary = MessengerStrings.pageConversationsSummary, icon = Vector.lucide("messages-square"))
    val Privacy = SettingsPage("privacy", MessengerStrings.pagePrivacy, order = 20, summary = MessengerStrings.pagePrivacySummary, icon = Vector.lucide("shield"))
    val Notifications = SettingsPage("notifications", MessengerStrings.pageNotifications, order = 30, summary = MessengerStrings.pageNotificationsSummary, icon = Vector.lucide("bell"))
    val Media = SettingsPage("media", MessengerStrings.pageMedia, order = 40, summary = MessengerStrings.pageMediaSummary, icon = Vector.lucide("images"))
    val Navigation = SettingsPage("navigation", MessengerStrings.pageNavigation, order = 50, summary = MessengerStrings.pageNavigationSummary, icon = Vector.lucide("panel-bottom"))
    val Appearance = SettingsPage("appearance", MessengerStrings.pageAppearance, order = 60, summary = MessengerStrings.pageAppearanceSummary, icon = Vector.lucide("palette"))
    val MetaAi = SettingsPage("meta_ai", MessengerStrings.pageMetaAi, order = 70, summary = MessengerStrings.pageMetaAiSummary, icon = Vector.lucide("bot-off"))
    val Ads = SettingsPage("ads", MessengerStrings.pageAds, order = 80, summary = MessengerStrings.pageAdsSummary, icon = Vector.lucide("megaphone-off"))
}
