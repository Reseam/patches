// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SimCarrier")

package app.reseam.deezer.proxy

import android.os.Looper
import android.telephony.TelephonyManager
import app.reseam.deezer.settings.RegionSettings
import app.reseam.runtime.Export

private const val COUNTRY = "us"
private const val OPERATOR = "310260"
private const val OPERATOR_NAME = "T-Mobile"

/**
 * Deezer refuses sign-in to a SIM from a country it does not serve, whatever the connection, so
 * where requests go through the proxy the SIM matches its US exit. The main thread never waits on
 * the region check.
 */
private fun spoofed(): Boolean =
    RegionSettings.routeThroughProxy.value &&
        if (Looper.getMainLooper().isCurrentThread) DeezerRegion.closed else DeezerRegion.isClosed()

@Export
fun getSimCountryIso(manager: TelephonyManager): String = if (spoofed()) COUNTRY else manager.getSimCountryIso()

@Export
fun getNetworkCountryIso(manager: TelephonyManager): String = if (spoofed()) COUNTRY else manager.getNetworkCountryIso()

@Export
fun getSimOperator(manager: TelephonyManager): String = if (spoofed()) OPERATOR else manager.getSimOperator()

@Export
fun getNetworkOperator(manager: TelephonyManager): String = if (spoofed()) OPERATOR else manager.getNetworkOperator()

@Export
fun getSimOperatorName(manager: TelephonyManager): String =
    if (spoofed()) OPERATOR_NAME else manager.getSimOperatorName()

@Export
fun getNetworkOperatorName(manager: TelephonyManager): String =
    if (spoofed()) OPERATOR_NAME else manager.getNetworkOperatorName()
