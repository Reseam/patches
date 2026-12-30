// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.youtube.navbuttons.bindings.HomeTabs

private const val LOADING_LAYOUT = "com.google.android.apps.youtube.app.common.loading.SpecificNetworkErrorViewLoadingFrameLayout"
private const val LOADED = 2L
private const val HEADER_SPACE_BEFORE_LOADING = 45908407L
private const val HEADER_SPACE_IN_FILLED_LIST = 45894299L

val homeTabsHook = patch {
    compatibleWith(YOUTUBE)
    dependsOn(bottomBarHook, pageTabsHook)

    execute {
        registerPageTabsHook(HomeTabs.arrange)
        if (hasFeature(HEADER_SPACE_BEFORE_LOADING)) keepFeedBelowHeader()
    }
}

// The feed of Home runs behind YouTube's translucent header and starts below it. YouTube makes that space when the header changes
// after the page has loaded, as it does when the tabs appear in it. Without the tabs nothing changes.
private fun keepFeedBelowHeader() {
    val headerMoved = method("space below the header") {
        params(Type.Int)
        returns(Type.Void)
        literals(HEADER_SPACE_BEFORE_LOADING, HEADER_SPACE_IN_FILLED_LIST)
    }
    val page = klass(headerMoved.owner)
    val updateSpace = method("update the space below the header") { inClass(page); params(); returns(Type.Void); calls(headerMoved) }
    page.methods("page loaded") { calls { owner(LOADING_LAYOUT); params(Type.Int) } }.points("page loaded") {
        invokeVirtual { owner(LOADING_LAYOUT); params(Type.Int); returns(Type.Void) }
        argument(1) { literal(LOADED) }
    }.all.also { check(it.isNotEmpty()) { "Home never reports that it has loaded" } }
        .forEach { it.after { thisObject.call(updateSpace) } }
}
