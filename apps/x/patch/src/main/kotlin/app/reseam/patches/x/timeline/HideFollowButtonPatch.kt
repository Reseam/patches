// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.labelledField
import app.reseam.patches.x.core.xSettings
import app.reseam.x.settings.TimelineSettings
import app.reseam.x.settings.XStrings

val hideFollowButton = patch(XPatchStrings.hideFollowButton) {
    description(XPatchStrings.hideFollowButtonDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionTimeline, TimelineSettings.hideFollowButton))

    execute {
        gate(TimelineSettings.hideFollowButton) {
            openedPostState.method("<init>").after {
                thisObject.set(followButtonState, nullObject)
                thisObject.set(isSubscribeEligible, bool(false))
                thisObject.set(showMessageButton, bool(false))
            }
        }
    }
}

private val openedPostState = klass("openedPostState") { strings("FocalPostState(timelinePostState=") }

private val followButtonState = openedPostState.labelledField("followButtonState")

private val isSubscribeEligible = openedPostState.labelledField("isSubscribeEligible")

private val showMessageButton = openedPostState.labelledField("showMessageButton")
