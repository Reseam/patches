// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.ExtMethod
import app.reseam.patch.RunList
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtubecommon.MESSAGE_LITE
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.youtube.navigation.bindings.PageTabs

private const val BROWSE_RESULTS = 58173949L

private val tabHooks = RunList<ExtMethod>()

/** Hands the tabs of each page to [hook] before the app reads them. The hook is `(Collection tabs) -> Collection`. */
fun registerPageTabsHook(hook: ExtMethod) {
    tabHooks.add(hook)
}

val pageTabsHook = patch {
    compatibleWith(YOUTUBE)

    execute {
        PageTabs.encode.implement { returnValue(protobufBytes(param(0).cast(MESSAGE_LITE))) }
        PageTabs.decode.implement { returnValue(parseProtobuf(browseResults, "browse results", param(0)).field(tabsField)) }
    }
    afterDependents {
        tabList.captureArgumentAs("tabs", 0).before {
            capture("tabs").assign(tabHooks.values.fold(capture("tabs")) { tabs, hook -> call(hook, tabs) })
        }
    }
}

private val tabList = method("page tabs") {
    literals(BROWSE_RESULTS)
    params()
    calls { name("collect") }
}.point { invokeStatic { name("stream"); params("java.util.Collection") } }

private val tabsField = tabList.writer(0).field("page tabs field")

private val browseResults = classTarget("browse results") {
    bytecode.findClass(tabsField.owner) ?: error("The browse results class is missing")
}
