// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.fieldRef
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
import app.reseam.patches.x.core.fieldsByLabel
import app.reseam.patches.x.core.userId
import app.reseam.patches.x.core.userIdType
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.patches.x.featureswitches.forceFeatureSwitches
import app.reseam.x.settings.TimelineSettings
import app.reseam.x.settings.XStrings
import app.reseam.x.timeline.bindings.ReadingPosition

val restoreTimelinePosition = patch(XPatchStrings.restoreTimelinePosition) {
    description(XPatchStrings.restoreTimelinePositionDescription)
    compatibleWith(X)
    dependsOn(featureSwitchOverrides)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionTimeline, TimelineSettings.restoreTimelinePosition))

    execute {
        // On start X drops all but Home's newest 100 entries, and may show only the first 10 until it has refreshed.
        forceFeatureSwitches(
            TimelineSettings.restoreTimelinePosition,
            "android_xlite_home_timeline_start_trim_entries_to_keep" to "1000",
            "x_android_startup_for_you_first_screen_first_enabled" to "false",
        )

        val position = fieldsByLabel(scrollPosition.method("toString"))
        val entries = fieldsByLabel(loadedTimeline.method("toString")).getValue("timelineItems")

        ReadingPosition.entryId.implement { returnValue(param(0).cast(entryId.owner).callInterface(entryId.owner, entryId.name, entryId.proto)) }
        ReadingPosition.scrollPosition.implement { returnValue(newInstance(scrollPosition.descriptor, "(II)V", param(0), param(1))) }
        ReadingPosition.instructionType.implement { returnValue(param(0).cast(pageInstruction.descriptor).field(pageInstructionType)) }
        ReadingPosition.addedEntries.implement {
            val added = param(0).cast(pageInstruction.descriptor).field(fieldsByLabel(pageInstruction.method("toString")).getValue("onTimelineAddEntries"))
            whenNotNull(added) { returnValue(added.fieldOfType(ARRAY_LIST)) }
            returnNull()
        }
        ReadingPosition.addedEntryId.implement {
            val entry = param(0).cast(addedEntry.descriptor).fieldOfType(timelineEntry.descriptor)
            returnValue(entry.field(fieldsByLabel(timelineEntry.method("toString")).getValue("entry_id")))
        }
        appEntry { ReadingPosition.init(application) }

        gate(TimelineSettings.restoreTimelinePosition) {
            timelineEvents.before {
                whenInstanceOf(param(0), saveScrollPosition.descriptor) {
                    val shown = param(0).cast(saveScrollPosition.descriptor).fieldOfType(scrollPosition.descriptor)
                    val state = currentState()
                    whenInstanceOf(state, loadedTimeline.descriptor) {
                        val loaded = state.cast(loadedTimeline.descriptor)
                        ReadingPosition.keep(
                            thisObject.fieldOfType(userIdType).field(userId),
                            loaded.field(loadedTimelineType),
                            loaded.field(entries),
                            shown.field(position.getValue("firstVisibleItemIndex")),
                            shown.field(position.getValue("firstVisibleItemScrollOffset")),
                        )
                    }
                }
            }

            savedScrollPosition.after {
                val state = currentState()
                whenInstanceOf(state, loadedTimeline.descriptor) {
                    val loaded = state.cast(loadedTimeline.descriptor)
                    val found = ReadingPosition.find(
                        thisObject.fieldOfType(userIdType).field(userId),
                        loaded.field(loadedTimelineType),
                        loaded.field(entries),
                    )
                    whenNotNull(found) { returnValue(found.cast(scrollPosition.descriptor)) }
                }
            }

            // The page X loads on start replaces the cached ones, and the post being read is in there.
            storePage.point { calls(planPage) }
                .captureArgumentAs("instructions", 1 + planPage.parameterTypes.indexOf(ARRAY_LIST), ARRAY_LIST)
                .captureArgumentAs("refresh", 1 + planPage.parameterTypes.indexOf(refreshKind.descriptor), refreshKind.descriptor)
                .captureArgumentAs("replacesCache", 1 + planPage.parameterTypes.indexOf(Type.Boolean), Type.Boolean)
                .before {
                    val timeline = thisObject.fieldOfType(loadedTimelineType.type)
                    whenTrue(ReadingPosition.keepsCached(timeline, capture("refresh"), capture("instructions"))) {
                        capture("replacesCache").assign(bool(false))
                    }
                }

            // The list asks where to start once its posts are in, but no timeline answers any more. Only Home may:
            // elsewhere the answer would undo a scroll of X's own, such as a conversation's to its post.
            scrollPositionOnceLoaded.before {
                val state = thisObject.callInterface(shownState.owner, shownState.name, shownState.proto)
                    .callInterface(shownState.returnType, "getValue", "()${Type.Object}")
                whenInstanceOf(state, loadedTimeline.descriptor) {
                    whenTrue(ReadingPosition.isHome(state.cast(loadedTimeline.descriptor).field(loadedTimelineType))) {
                        returnValue(thisObject.callInterface(scrollPositionOnceLoaded.owner, savedScrollPosition.name, savedScrollPosition.proto))
                    }
                }
            }
        }
    }
}

private const val ARRAY_LIST = "Ljava/util/ArrayList;"
private const val PAGE_INSTRUCTION = "URTTimelineInstructionsFragment(__typename="

private val scrollPosition = klass("scrollPosition") { strings("ScrollPositionHolder(firstVisibleItemIndex=") }

private val saveScrollPosition = klass("saveScrollPosition") { strings("SaveScrollPosition(holder=") }

private val savedScrollPosition = method("savedScrollPosition") {
    inClass(timeline)
    returns(scrollPosition.descriptor)
    paramCount(0)
}

// Home's tabs wrap their timeline and pass on what this interface asks, except for its default methods.
private val timelineInterface = classTarget("timelineInterface") {
    timeline.classDef.interfaces.mapNotNull(bytecode::findClass).single { it.method(savedScrollPosition.name, savedScrollPosition.proto) != null }
}

private val scrollPositionOnceLoaded = methodTarget("scrollPositionOnceLoaded") {
    timelineInterface.classDef.virtualMethods.single { it.returnType == scrollPosition.descriptor && it.instructionCount > 0 }
}

private val shownState = methodTarget("shownState") {
    timelineInterface.classDef.virtualMethods.single { method ->
        method.instructionCount == 0 && method.parameterTypes.isEmpty() &&
            bytecode.findClass(method.returnType)?.method("getValue", "()${Type.Object}") != null
    }
}

private val timelinePost = klass("timelinePost") { strings("UrtTimelinePost(postResult=") }

// Every kind of entry has an id. A post's other interfaces have text of their own, so its labelled id picks the getter.
private val entryId = methodTarget("entryId") {
    val id = fieldsByLabel(timelinePost.method("toString")).getValue("entryId")
    val getter = timelinePost.classDef.virtualMethods.single { method ->
        method.name != "toString" && method.returnType == Type.String && method.instructions.any { it.fieldRef == id }
    }
    timelinePost.classDef.interfaces.firstNotNullOf { bytecode.findClass(it)?.method(getter.name, getter.proto) }
}

private val timelineRepository = klass("timelineRepository") { strings("Timeline Repository init -") }

private val refreshKind = klass("refreshKind") { enumConstants("PULL_TO_REFRESH", "AUTO_REFRESH", "OLDER_THAN") }

// Works out what a page's instructions change in the cache.
private val planPage = klass("pagePlan") { strings("type == Navigate but navigateToEntryId is null?") }.method("<init>")

private val storePage = method("storePage") {
    inClass(timelineRepository)
    calls(planPage)
}

private val pageInstruction = klass("pageInstruction") { strings(PAGE_INSTRUCTION) }
private val pageInstructionType = pageInstruction.method("toString")
    .point { string(PAGE_INSTRUCTION) }
    .next { field { owner(pageInstruction.descriptor) } }
    .field()

private val timelineEntry = klass("timelineEntry") { strings("TimelineTimelineEntry(content=") }

private val addedEntry = klass("addedEntry") { strings("Entry(timelineTimelineEntry=") }
