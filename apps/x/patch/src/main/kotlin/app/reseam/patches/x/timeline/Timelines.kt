// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.CodeScope
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.point
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patches.x.core.labelledField
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.patches.x.featureswitches.forceFeatureSwitches

internal val timeline = klass("timeline") { strings("paginationSessionId", "paginationStarted") }

/** The state of a timeline that has posts to show. */
internal val loadedTimeline = klass("loadedTimeline") { strings("Success(timelineType=") }

internal val loadedTimelineType = loadedTimeline.method("toString")
    .point { string("Success(timelineType=") }
    .next { field { owner(loadedTimeline.descriptor) } }
    .field()

internal val timelineItems = loadedTimeline.labelledField("timelineItems")

internal val timelineRefreshEvent = klass("timelineRefreshEvent") { strings("RefreshTimeline") }

/** Takes everything the UI tells a timeline. */
internal val timelineEvents = method("timelineEvents") {
    inClass(timeline)
    params(timelineRefreshEvent.classDef.interfaces.single())
}

internal val timelineState = timelineEvents
    .point { checkCast(loadedTimeline.classDef.interfaces.single()) }
    .previous { field { owner(timeline.descriptor) } }
    .field()

/** What the timeline shows now, inside a hook of [timeline]'s own method. */
internal fun CodeScope.currentState(): ValueRef = thisObject.timelineState()

internal fun ValueRef.timelineState(): ValueRef =
    field(timelineState).callInterface(timelineState.type, "getValue", "()${Type.Object}")

internal val timelineInit = timeline.method("<init>")

/** Tells which timeline it is, even while it is empty. The source of its posts has it. */
internal val timelineKind = methodTarget("timelineKind") {
    timeline.classDef.instanceFields
        .mapNotNull { bytecode.findClass(it.fieldType) }
        .flatMap { it.virtualMethods }
        .single { it.returnType == timelineType.descriptor && it.parameterTypes.isEmpty() }
}

/** Makes X load the next page after one whose posts [setting] all hides. Requires [featureSwitchOverrides]. */
internal fun PatchRuntime.keepLoadingPages(setting: ToggleSetting) =
    forceFeatureSwitches(setting, "x_android_timeline_bottom_paging_recheck_after_page_enabled" to "true")
