// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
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

val hidePostMetrics = patch(XPatchStrings.hidePostMetrics) {
    description(XPatchStrings.hidePostMetricsDescription)
    compatibleWith(X)
    settings(
        xSettings,
        section(
            XSettingsPages.Home,
            XStrings.sectionTimeline,
            TimelineSettings.hideViewCounts,
            TimelineSettings.hideReplyCounts,
            TimelineSettings.hideRepostCounts,
            TimelineSettings.hideLikeCounts,
            TimelineSettings.hideBookmarkCounts,
            TimelineSettings.showOpenedPostCounts,
        ),
    )

    execute {
        gate(TimelineSettings.hideViewCounts) {
            actionButton.before {
                whenEqual(param(0), enumValue(actionType.descriptor, "ViewCount")) { returnVoid() }
            }
        }

        // The raw count stays: it picks the like animation.
        actionButtonCallers.all.forEach { caller ->
            val drawsActionBar = klass(caller.owner).classDef.instanceFields.any { it.fieldType == actionBarState.descriptor }
            caller.point { calls(actionButton) }
                .captureArgumentAs("action", 0)
                .captureArgumentAs("count", countText)
                .before {
                    val actionBar = if (drawsActionBar) thisObject.fieldOfType(actionBarState.descriptor) else nullObject
                    capture("count").assign(PostMetrics.visibleCount(capture("action"), capture("count"), actionBar))
                }
        }

        val drawActionBar = openedPost().point { invokeStatic { hasParam(actionBarState.descriptor); returns(Type.Void) } }
        drawActionBar
            .captureArgumentAs("actionBar", drawActionBar.callee().parameterTypes.indexOf(actionBarState.descriptor))
            .before { PostMetrics.markOpened(capture("actionBar")) }

        // The opened post's line formats "N Views" only for a non-null count.
        openedPostLines().all.forEach { line ->
            line.before {
                whenTrue(PostMetrics.hidesOpenedPostViews()) { paramOfType(BOXED_LONG).assign(nullObject) }
            }
        }
    }
}
