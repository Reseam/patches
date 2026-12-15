// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.anydesk.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object AnyDeskSettings : SettingsGroup(AnyDeskStrings) {
    val hideLicenseBanner by toggle(default = true, icon = Vector.lucide("panel-top-close"))
    val showAnyDeskOneToggle by toggle(default = false, icon = Vector.lucide("gem"))
    val hidePromoTiles by toggle(default = true, icon = Vector.lucide("megaphone-off"))
    val hidePromoPopups by toggle(default = true, icon = Vector.lucide("message-square-off"))
    val hideSetupPrompts by toggle(default = true, icon = Vector.lucide("bell-off"))
    val hideAddressBookLogoutNotice by toggle(default = true, icon = Vector.lucide("log-out"))
    val skipScamWarningCountdown by toggle(default = false, icon = Vector.lucide("timer-off"))
    val disableTutorials by toggle(default = true, icon = Vector.lucide("lightbulb-off"))
    val hideLanguageChangePrompt by toggle(default = true, icon = Vector.lucide("languages"))
    val disableTelemetry by toggle(default = true, icon = Vector.lucide("eye-off"))
}
