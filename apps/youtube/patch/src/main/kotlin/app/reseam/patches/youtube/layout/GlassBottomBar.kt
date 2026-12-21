// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.invoke
import app.reseam.patch.patch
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

    execute { overrideBooleanFeature(GLASS_BOTTOM_BAR, BottomBar.useGlass) }
}
