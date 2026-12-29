// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.Type
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.x.settings.TimelineSettings
import app.reseam.x.settings.XStrings

val hideDislike = patch(XPatchStrings.hideDislike) {
    description(XPatchStrings.hideDislikeDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionTimeline, TimelineSettings.hideDislike))

    execute {
        gate(TimelineSettings.hideDislike) {
            inConversation.captureAs("inConversation", Type.Boolean).after { capture("inConversation").assign(bool(false)) }
        }
    }
}

// X puts Dislike in a reply's view count slot only while the bar is in a conversation or notifications.
// The bar reads that flag just after the post's reply flag, and nowhere else.
private val inConversation = actionBarEntries
    .point { field { owner(isDownvoted.owner); name(isDownvoted.name) } }
    .next { field { owner(actionBarEntries.owner); type(Type.Boolean) } }
