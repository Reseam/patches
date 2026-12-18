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
import app.reseam.patches.x.core.disablePagerSwipes
import app.reseam.patches.x.core.horizontalPager
import app.reseam.patches.x.core.xSettings
import app.reseam.x.settings.HomeSettings
import app.reseam.x.settings.XStrings

val disableHomeTabSwipe = patch(XPatchStrings.disableHomeTabSwipe) {
    description(XPatchStrings.disableHomeTabSwipeDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionHome, HomeSettings.disableHomeTabSwipe))

    execute {
        gate(HomeSettings.disableHomeTabSwipe) { homePager.disablePagerSwipes(horizontalPager) }
    }
}

private val childPages = klass("childPages") { strings("ChildPages(items=") }

// Home's pager lambda keeps its ChildPages in a typed field; merged lambdas of other pagers store it as Object.
private val homePager = method("homePager") {
    calls(horizontalPager)
    accesses { type(childPages.descriptor) }
}
