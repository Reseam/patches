// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.clientContextHook
import app.reseam.patches.youtube.internal.hookBrowseAppVersion
import app.reseam.youtube.misc.bindings.YouTab
import app.reseam.youtube.settings.AppearanceSettings
import app.reseam.youtube.settings.YouTubeStrings

val restoreOldYouTab = patch(YouTubePatchStrings.restoreOldYouTab) {
    description(YouTubePatchStrings.restoreOldYouTabDescription)
    compatibleWith(YOUTUBE)
    dependsOn(clientContextHook)
    settings(youTubeSettings, section(YouTubeSettingsPages.Appearance, YouTubeStrings.sectionLayout, AppearanceSettings.oldYouTab))

    execute { hookBrowseAppVersion(YouTab.pageAppVersion) }
}
