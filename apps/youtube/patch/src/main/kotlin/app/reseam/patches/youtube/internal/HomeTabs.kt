// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtubecommon.MESSAGE_LITE
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.youtube.navbuttons.bindings.HomeTabs

private const val BROWSE_RESULTS = 58173949L

/** Hands the tabs of each page to the extension before the app reads them. */
val homeTabsHook = patch {
    compatibleWith(YOUTUBE)
    dependsOn(bottomBarHook)

    execute {
        HomeTabs.encode.implement { returnValue(protobufBytes(param(0).cast(MESSAGE_LITE))) }
        HomeTabs.decode.implement { returnValue(parseProtobuf(browseResults, "browse results", param(0)).field(tabsField)) }
        tabList.captureArgumentAs("tabs", 0).before { capture("tabs").assign(HomeTabs.arrange(capture("tabs"))) }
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
