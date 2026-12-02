// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.privacy

import app.reseam.messenger.privacy.bindings.NearbyScans
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.PrivacySettings
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

private const val WIFI_MANAGER = "android.net.wifi.WifiManager"
private const val WIFI_INFO = "android.net.wifi.WifiInfo"

val blockNearbyScans = patch(MessengerPatchStrings.blockNearbyScans) {
    description(MessengerPatchStrings.blockNearbyScansDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Privacy, MessengerStrings.sectionPrivacy, PrivacySettings.blockNearbyScans))

    execute {
        bytecode.redirectCalls(WIFI_MANAGER, "getScanResults", NearbyScans.scanResults)
        bytecode.redirectCalls(WIFI_MANAGER, "startScan", NearbyScans.startScan)
        bytecode.redirectCalls(WIFI_INFO, "getSSID", NearbyScans.ssid)
        bytecode.redirectCalls(WIFI_INFO, "getBSSID", NearbyScans.bssid)
        gate(PrivacySettings.blockNearbyScans) { foregroundLocation.alwaysReturn() }
    }
}

private val foregroundLocation = method("foregroundLocation") {
    inClass(klass("foregroundLocationController") { strings("session_scan_count") })
    hasParam(Type.Long)
    returns(Type.Void)
}
