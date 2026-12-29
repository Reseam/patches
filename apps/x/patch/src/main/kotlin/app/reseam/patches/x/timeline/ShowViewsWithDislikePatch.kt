// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.reserveLocal
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.x.actionbar.bindings.ActionBar
import app.reseam.x.settings.TimelineSettings
import app.reseam.x.settings.XStrings

val showViewsWithDislike = patch(XPatchStrings.showViewsWithDislike) {
    description(XPatchStrings.showViewsWithDislikeDescription)
    compatibleWith(X)
    dependsOn(actionBar, featureSwitchOverrides)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionTimeline, TimelineSettings.showViewsWithDislike))

    execute {
        val postEntries = actionBarEntries.reserveLocal("postEntries", barEntries.type)
        actionBarEntries.point { invokeInterface { params(); returns(barEntries.type) } }
            .next { resultOf(barEntries.type) }
            .captureAs("postEntries")
            .after { local(postEntries).assign(capture("postEntries")) }
        gate(TimelineSettings.showViewsWithDislike) {
            completeEntries.before { ActionBar.restoreViewsAfterDislike(capture("entries"), local(postEntries)) }
        }
        fitButtonsClosely(TimelineSettings.showViewsWithDislike)
    }
}
