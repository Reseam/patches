// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.invoke
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE_PACKAGE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.bottomBarHook
import app.reseam.patches.youtube.internal.overrideBooleanFeature
import app.reseam.youtube.navbuttons.bindings.BottomBar
import app.reseam.youtube.settings.AppearanceSettings
import app.reseam.youtube.settings.YouTubeStrings

private const val GLASS_BOTTOM_BAR = 45866727L

val glassBottomBar = patch(YouTubePatchStrings.glassBottomBar) {
    description(YouTubePatchStrings.glassBottomBarDescription)
    compatibleWith(YOUTUBE_PACKAGE("21.51.370"))
    dependsOn(bottomBarHook)
    settings(youTubeSettings, section(YouTubeSettingsPages.Appearance, YouTubeStrings.sectionLayout, AppearanceSettings.bottomBar))

    execute {
        overrideBooleanFeature(GLASS_BOTTOM_BAR, BottomBar.useGlass)
        shortsBehindBar()
    }
}

// YouTube has some accounts' Shorts run behind the bar and keep their controls above it. Under the glass bar it moves the
// page above the bar as well, which leaves the space twice.
private fun PatchRuntime.shortsBehindBar() {
    val bar = resources.id("id", "bottom_bar_container")?.toLong() ?: error("id/bottom_bar_container is missing")
    val keepsClear = method("page keeps clear of the glass bar") {
        literals(bar)
        params(Type.Boolean)
        returns(Type.Boolean)
    }
    val openPage = keepsClear.point("open page") { opcode(Opcode.IGET); field { type(Type.Int) } }.field("open page")
    val shortSpace = method("space a Short keeps clear") {
        inClass(klass(keepsClear.owner))
        params(Type.Int)
        returns(Type.Void)
    }.point("kept space") { opcode(Opcode.IPUT); field { type(Type.Int) } }.field("kept space")
    keepsClear.after { returnValue(BottomBar.keepsClear(result, thisObject.field(shortSpace), thisObject.field(openPage))) }
}
