// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.actionType
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.x.postmetrics.bindings.PostMetrics
import app.reseam.x.settings.TimelineSettings
import app.reseam.x.settings.XStrings

val exactViewCounts = patch(XPatchStrings.exactViewCounts) {
    description(XPatchStrings.exactViewCountsDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionTimeline, TimelineSettings.exactViewCounts))

    execute {
        gate(TimelineSettings.exactViewCounts) {
            actionButton.before {
                whenEqual(param(0), enumValue(actionType.descriptor, "ViewCount")) {
                    val count = paramOfType(BOXED_LONG)
                    whenNotNull(count) {
                        param(countText).assign(PostMetrics.exactCount(count.callVirtual(BOXED_LONG, "longValue", "()J")))
                    }
                }
            }
            openedPostViews()
                .point { invokeStatic { params(Type.Long, "android.content.res.Resources"); returns(Type.String) } }
                .next { resultOf(Type.String) }
                .captureAs("count")
                .after { capture("count").assign(PostMetrics.exactCount(param(0))) }
        }
    }
}
