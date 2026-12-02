// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("NearbyScans")

package app.reseam.messenger.privacy

import android.net.wifi.ScanResult
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import app.reseam.messenger.settings.PrivacySettings
import app.reseam.runtime.Export

// What Android reports to an app without location access.
private const val UNKNOWN_SSID = "<unknown ssid>"
private const val UNKNOWN_BSSID = "02:00:00:00:00:00"

private val blocked get() = PrivacySettings.blockNearbyScans.value

@Export
fun scanResults(wifi: WifiManager): List<ScanResult> = if (blocked) emptyList() else wifi.scanResults

@Suppress("DEPRECATION")
@Export
fun startScan(wifi: WifiManager): Boolean = !blocked && wifi.startScan()

@Export
fun ssid(info: WifiInfo): String? = if (blocked) UNKNOWN_SSID else info.ssid

@Export
fun bssid(info: WifiInfo): String? = if (blocked) UNKNOWN_BSSID else info.bssid
