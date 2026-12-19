// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.navigation

import app.reseam.instagram.navigation.bindings.GestureNavigation
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.instagram.settings.NavigationSettings
import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

private const val ACTIVITY = "android.app.Activity"

val removeSpaceBelowNavigationBar = patch(InstagramPatchStrings.removeSpaceBelowNavigationBar) {
    description(InstagramPatchStrings.removeSpaceBelowNavigationBarDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Appearance, InstagramStrings.sectionNavigation, NavigationSettings.removeSpaceBelow))

    execute {
        gate(NavigationSettings.removeSpaceBelow) {
            fixedBarMargin.before {
                whenTrue(GestureNavigation.isOn(param(0).fieldOfType(ACTIVITY))) { param(1).assign(int(0)) }
            }
            floatingBarPadding.before {
                whenTrue(GestureNavigation.isOn(param(0))) { returnValue(int(0)) }
            }
        }
    }
}

private val fixedBarMargin = method("fixedBarMargin") { strings("SwipeNavigationStatusBarManagerHideNavBarLayout") }

private val systemBarHeight = method("systemBarHeight") {
    strings("navigation_bar_height", "config_showNavigationBar")
    returns(Type.Int)
}

private val floatingBarPadding = method("floatingBarPadding") {
    calls(systemBarHeight)
    params(ACTIVITY, Type.Int, Type.Boolean)
    returns(Type.Int)
}
