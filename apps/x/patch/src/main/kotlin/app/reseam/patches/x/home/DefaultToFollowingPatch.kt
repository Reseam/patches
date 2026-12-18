// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.home

import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.singleton
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.disableFeatureSwitches
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.x.settings.HomeSettings
import app.reseam.x.settings.XStrings

val defaultToFollowing = patch(XPatchStrings.defaultToFollowing) {
    description(XPatchStrings.defaultToFollowingDescription)
    compatibleWith(X)
    dependsOn(featureSwitchOverrides)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionHome, HomeSettings.defaultToFollowing))

    execute {
        disableFeatureSwitches(HomeSettings.defaultToFollowing, "android_home_back_open_for_you_on_app_restart_enabled")

        // Every path through the lookup, including its fallbacks to For You, returns the starting tab.
        gate(HomeSettings.defaultToFollowing) {
            initialHomeTab.after {
                returnValue(staticField(followingHomeTabInstance))
            }
        }
    }
}

val initialHomeTab = method("initialHomeTab") { strings("PreferredTabRepo") }
val followingHomeTab = klass("followingHomeTab") {
    strings("Following")
    extends(initialHomeTab.returnType)
}

val followingHomeTabInstance = followingHomeTab.singleton("followingHomeTabInstance")
