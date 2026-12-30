// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.reserveLocal
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.youtube.navigation.bindings.BrowsePage

val browsePageHook = patch {
    compatibleWith(YOUTUBE)

    execute {
        browsePageShown.before { BrowsePage.shown(protobufBytes(param(0))) }
        // Going back lays a page out before it is told that it is shown.
        browsePageView.before {
            val endpoint = thisObject.field(browsePageEndpoint)
            whenNotNull(endpoint) { BrowsePage.shown(protobufBytes(endpoint)) }
        }
        // A page is handed its endpoint once more when it is left, after the one below it is laid out.
        val onScreen = browsePageStopped.reserveLocal("pageOnScreen", Type.String)
        browsePageStopped.before { local(onScreen).assign(BrowsePage.beforeStop()) }
        browsePageStopped.after { BrowsePage.afterStop(local(onScreen)) }
    }
}

private val browsePageView = method("browsePageView") {
    strings("Browse Fragment was given a navigation endpoint without browse data.")
    returns(Type.View)
}

private val browsePage = classTarget("browsePage") {
    bytecode.findClass(browsePageView.owner) ?: error("The browse page class is missing")
}

private val browsePageEndpoint = browsePageView.point("browse page endpoint") {
    opcode(Opcode.IGET_OBJECT)
    field { owner(browsePage.descriptor); type(navigationEndpoint.descriptor) }
}.field()

// The page is handed its endpoint each time it is shown, a page returned to with Back included.
internal val browsePageShown = method("browsePageShown") {
    inClass(browsePage)
    params(navigationEndpoint.descriptor)
    returns(Type.Void)
}

private val browsePageStopped = method("browsePageStopped") {
    inClass(browsePage)
    params()
    returns(Type.Void)
    calls(browsePageShown)
}
