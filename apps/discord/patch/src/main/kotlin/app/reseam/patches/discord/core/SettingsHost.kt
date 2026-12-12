// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.core

import app.reseam.discord.bindings.SettingsRow
import app.reseam.discord.phoenix.features.bindings.Settings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.function
import app.reseam.patch.method
import app.reseam.patch.settings.addReactPackage
import app.reseam.patch.settings.settingsHost
import app.reseam.patches.bundle.moduleExports
import app.reseam.patches.bundle.reseamAbout
import app.reseam.patches.bundle.reseamBrand
import app.reseam.patches.discord.phoenix.phoenixRuntime
import app.reseam.patches.discord.update.stableVersionCode

val discordSettings = settingsHost("discord") {
    compatibleWith(DISCORD)
    dependsOn(discordModules, phoenixRuntime, stableVersionCode)
    brand(reseamBrand)
    about(reseamAbout)

    install {
        reactPackageList.after { addReactPackage(result) }
        settingRows.after { SettingsRow.addReseamRow(moduleExports) }
        settingsList.after { returnValue(SettingsRow.withReseamSection(result)) }
        appEntry { Settings.reseamSettings() }
    }
}

/** The module that defines every row in Discord's settings, keyed by setting. */
internal val settingRows = function {
    name("")
    strings("MobileUserSettings", "SETTING_RENDERER_CONFIG")
    paramCount(7)
}

/** Lists the sections of Discord's main settings screen and the rows in each. */
private val settingsList = function {
    name("")
    strings("createList", "SCAN_QR_CODE", "SHOW_DEV_TOOLS", "DESIGN_SYSTEMS")
    paramCount(0)
}

// Hooked here rather than on DefaultReactHostDelegate so the injected runtime classes resolve.
internal val reactPackageList = method("reactPackageList") {
    returns(Type.ArrayList)
    strings("NitroFetch-prewarm", "NativeAdsModule")
    paramCount(0)
}
