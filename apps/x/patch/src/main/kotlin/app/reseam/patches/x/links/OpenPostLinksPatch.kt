// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.links

import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.x.settings.LinkSettings
import app.reseam.x.settings.XStrings

val openPostLinks = patch(XPatchStrings.openPostLinks) {
    description(XPatchStrings.openPostLinksDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Links, XStrings.sectionLinks, LinkSettings.openPostLinks))

    execute {
        gate(LinkSettings.openPostLinks) { injectionOptedOut.alwaysReturn(true) }
    }
}

// The status link matcher hands the post to Home as a timeline injection unless this says the user opted out:
// X's opt-out switch together with its own navigation setting.
private val injectionOptedOut = method("postInjectionOptedOut") {
    strings("android_home_timeline_status_injections_opt_out_setting_enabled", "navigation_post_injection")
    returns(Type.Boolean)
}
