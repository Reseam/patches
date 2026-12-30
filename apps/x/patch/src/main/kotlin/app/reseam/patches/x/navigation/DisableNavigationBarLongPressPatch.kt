// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.navigation

import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.stringId
import app.reseam.patches.x.core.xSettings
import app.reseam.x.navigation.bindings.TabLongPress
import app.reseam.x.settings.NavigationSettings
import app.reseam.x.settings.XStrings

private const val MAP = "Ljava/util/Map;"

val disableNavigationBarLongPress = patch(XPatchStrings.disableNavigationBarLongPress) {
    description(XPatchStrings.disableNavigationBarLongPressDescription)
    compatibleWith(X)
    settings(
        xSettings,
        section(XSettingsPages.Navigation, XStrings.sectionNavigation, NavigationSettings.disableHomeLongPress, NavigationSettings.disableExploreLongPress, NavigationSettings.disableMessagesLongPress),
    )

    execute {
        // The normal bar, the glass bar and the large-screen rail all take their long presses from this map.
        method("landingScreen") { literals(stringId("tab_long_press_switch_accounts")) }
            .point { invokeInterface { params(); returns(MAP) } }
            .next { resultOf(MAP) }
            .captureAs("longPresses", MAP)
            .after { capture("longPresses").assign(TabLongPress.enabled(capture("longPresses"))) }
    }
}
