// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.navigation

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.patches.x.featureswitches.forceFeatureSwitches
import app.reseam.x.settings.NavigationSettings
import app.reseam.x.settings.XStrings

val glassNavigationBar = patch(XPatchStrings.glassNavigationBar) {
    description(XPatchStrings.glassNavigationBarDescription)
    compatibleWith(X)
    dependsOn(featureSwitchOverrides)
    settings(xSettings, section(XSettingsPages.Navigation, XStrings.sectionNavigation, NavigationSettings.glassNavigationBar))

    execute {
        forceFeatureSwitches(NavigationSettings.glassNavigationBar, "android_x_lite_glass_bottom_nav_enabled" to "true")
    }
}
