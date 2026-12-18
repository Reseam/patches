// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.action
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object AdvancedSettings : SettingsGroup(XStrings, X_KEYS) {
    val blockInstalledAppsScan by toggle(default = true, icon = Vector.lucide("scan-search"))
    val disableAdTracking by toggle(default = true, icon = Vector.lucide("eye-off"))
    val featureSwitches by action(icon = Vector.lucide("flask-conical"))
    val featureSwitchOverrides by text(default = "", multiline = true)
    val showImportOnLaunch by toggle(default = true, icon = Vector.lucide("download"))
    val exportLogin by action(icon = Vector.lucide("copy"))
}
