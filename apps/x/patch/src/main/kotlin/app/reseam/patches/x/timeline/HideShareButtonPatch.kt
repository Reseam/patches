// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.x.actionbar.bindings.ActionBar
import app.reseam.x.settings.TimelineSettings
import app.reseam.x.settings.XStrings

val hideShareButton = patch(XPatchStrings.hideShareButton) {
    description(XPatchStrings.hideShareButtonDescription)
    compatibleWith(X)
    dependsOn(actionBar)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionTimeline, TimelineSettings.hideShareButton))

    execute {
        gate(TimelineSettings.hideShareButton) {
            completeEntries.before {
                whenFalse(thisObject.field(isOpenedPost)) { ActionBar.removeShare(capture("entries")) }
            }
        }
    }
}
