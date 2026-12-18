// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.patches.x.featureswitches.forceFeatureSwitches
import app.reseam.x.settings.TimelineSettings
import app.reseam.x.settings.XStrings

private val HOME_TIMELINES = listOf("FOR_YOU", "FOLLOWING", "RANKED_FOLLOWING", "HOME_SUBSCRIBED")

val disableAutoRefresh = patch(XPatchStrings.disableAutoRefresh) {
    description(XPatchStrings.disableAutoRefreshDescription)
    compatibleWith(X)
    dependsOn(featureSwitchOverrides)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionTimeline, TimelineSettings.disableAutoRefresh))

    execute {
        forceFeatureSwitches(
            TimelineSettings.disableAutoRefresh,
            "timeline_auto_refresh_on_foreground_timeout_millis" to Int.MAX_VALUE.toString(),
        )

        // After a cold start the policy refreshes on first resume regardless of the timeout. Skip it only when
        // posts are already shown: for an empty timeline it is the only load.
        gate(TimelineSettings.disableAutoRefresh) {
            resumeRefresh.point { calls(shouldRefresh) }
                .previous { field { type(timeline.descriptor) } }.captureAs("timeline")
                .next { calls(shouldRefresh) }
                .next { resultOf(Type.Boolean) }.captureAs("refresh")
                .after {
                    val state = capture("timeline").field(timelineState)
                        .callInterface(timelineState.type, "getValue", "()${Type.Object}")
                    whenInstanceOf(state, loadedTimeline.descriptor) {
                        val type = state.cast(loadedTimeline.descriptor).field(loadedTimelineType)
                        for (home in HOME_TIMELINES) {
                            whenEqual(type, staticField(timelineType.enumConstant(home))) { capture("refresh").assign(bool(false)) }
                        }
                    }
                }
        }
    }
}

private val refreshPolicy = klass("refreshPolicy") { strings("has_refreshed_atleast_once", "last_fetched_time") }

private val policyShouldRefresh = method("policyShouldRefresh") {
    inClass(refreshPolicy)
    returns(Type.Boolean)
    paramCount(0)
    calls { owner("Lkotlin/time/Instant;") }
}

private val shouldRefresh = methodTarget("shouldRefresh") {
    refreshPolicy.classDef.interfaces
        .firstNotNullOf { bytecode.findClass(it)?.method(policyShouldRefresh.name, policyShouldRefresh.proto) }
}

private val resumeRefresh = method("timelineResumeRefresh") {
    name("onResume")
    calls(shouldRefresh)
}

private val timeline = klass("timeline") { strings("paginationSessionId", "paginationStarted") }

private val loadedTimeline = klass("loadedTimeline") { strings("Success(timelineType=") }

private val loadedTimelineType = loadedTimeline.method("toString")
    .point { string("Success(timelineType=") }
    .next { field { owner(loadedTimeline.descriptor) } }
    .field()

private val timelineType = klass("timelineType") { enumConstants(*HOME_TIMELINES.toTypedArray()) }

private val timelineRefreshEvent = klass("timelineRefreshEvent") { strings("RefreshTimeline") }

private val timelineState = method("timelineEvents") {
    inClass(timeline)
    params(timelineRefreshEvent.classDef.interfaces.single())
}.point { checkCast(loadedTimeline.classDef.interfaces.single()) }
    .previous { field { owner(timeline.descriptor) } }
    .field()
