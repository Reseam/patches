// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

internal val timeline = klass("timeline") { strings("paginationSessionId", "paginationStarted") }

/** The state of a timeline that has posts to show. */
internal val loadedTimeline = klass("loadedTimeline") { strings("Success(timelineType=") }

internal val loadedTimelineType = loadedTimeline.method("toString")
    .point { string("Success(timelineType=") }
    .next { field { owner(loadedTimeline.descriptor) } }
    .field()

private val timelineRefreshEvent = klass("timelineRefreshEvent") { strings("RefreshTimeline") }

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
internal fun CodeScope.currentState(): ValueRef =
    thisObject.field(timelineState).callInterface(timelineState.type, "getValue", "()${Type.Object}")
