// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Analytics")

package app.reseam.messenger.privacy

import app.reseam.messenger.settings.TrackingSettings
import app.reseam.runtime.Export

@Export
fun blocked(event: String?): Boolean = when (event) {
    "fb_ads_fine_grained_dwell" -> TrackingSettings.blockAttentionTime.value
    "click_to_message_ad_app_switch_success" -> TrackingSettings.blockInboxAdLogs.value
    else -> false
}

private val liveConnectionReports = listOf("/mqtt_health_stats", "/fbns_exp_logging")

@Export
fun dropsTopic(topic: String?): Boolean = TrackingSettings.blockLiveConnectionLogs.value && topic in liveConnectionReports
