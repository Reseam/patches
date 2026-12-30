// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.tiktok.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object PrivacySettings : SettingsGroup(TikTokStrings) {
    val disableTelemetry by toggle(default = false, icon = Vector.lucide("eye-off"))
    val disableWatchHistory by toggle(default = false, icon = Vector.lucide("rotate-ccw-clock"))
    val hideTypingIndicator by toggle(default = false, icon = Vector.lucide("keyboard-off"))
    val disableSearchHistory by toggle(default = false, icon = Vector.lucide("search-slash"))
    val spoofSim by toggle(default = true, icon = Vector.lucide("contact"))
    val spoofSimCountry by
        choice(
            default = "us",
            choices =
                listOf(
                    Choice("au", Verbatim("Australia")),
                    Choice("br", Verbatim("Brazil")),
                    Choice("ca", Verbatim("Canada")),
                    Choice("fr", Verbatim("France")),
                    Choice("de", Verbatim("Germany")),
                    Choice("hk", Verbatim("Hong Kong")),
                    Choice("id", Verbatim("Indonesia")),
                    Choice("ie", Verbatim("Ireland")),
                    Choice("it", Verbatim("Italy")),
                    Choice("jp", Verbatim("Japan")),
                    Choice("my", Verbatim("Malaysia")),
                    Choice("mx", Verbatim("Mexico")),
                    Choice("nl", Verbatim("Netherlands")),
                    Choice("nz", Verbatim("New Zealand")),
                    Choice("no", Verbatim("Norway")),
                    Choice("ph", Verbatim("Philippines")),
                    Choice("pl", Verbatim("Poland")),
                    Choice("pt", Verbatim("Portugal")),
                    Choice("sa", Verbatim("Saudi Arabia")),
                    Choice("sg", Verbatim("Singapore")),
                    Choice("za", Verbatim("South Africa")),
                    Choice("kr", Verbatim("South Korea")),
                    Choice("es", Verbatim("Spain")),
                    Choice("se", Verbatim("Sweden")),
                    Choice("ch", Verbatim("Switzerland")),
                    Choice("tw", Verbatim("Taiwan")),
                    Choice("th", Verbatim("Thailand")),
                    Choice("tr", Verbatim("Turkey")),
                    Choice("ae", Verbatim("United Arab Emirates")),
                    Choice("gb", Verbatim("United Kingdom")),
                    Choice("us", Verbatim("United States")),
                    Choice("vn", Verbatim("Vietnam")),
                ),
            icon = Vector.lucide("languages"),
        )
}

object PermissionSettings : SettingsGroup(TikTokStrings) {
    val stopNotificationRequests by toggle(default = false, icon = Vector.lucide("bell-off"))
    val stopContactsRequests by toggle(default = true, icon = Vector.lucide("contact"))
    val stopLocationRequests by toggle(default = true, icon = Vector.lucide("map-pin-off"))
    val stopMediaRequests by toggle(default = false, icon = Vector.lucide("image-off"))
    val stopNearbyDevicesRequests by toggle(default = true, icon = Vector.lucide("bluetooth-off"))
    val stopCameraRequests by toggle(default = false, icon = Vector.lucide("camera-off"))
    val stopMicrophoneRequests by toggle(default = false, icon = Vector.lucide("mic-off"))
}
