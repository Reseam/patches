// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.misc.bindings.LayoutExperiments
import app.reseam.youtube.settings.AdvancedSettings
import app.reseam.youtube.settings.YouTubeStrings

val disableLayoutExperiments = patch(YouTubePatchStrings.disableLayoutExperiments) {
    description(YouTubePatchStrings.disableLayoutExperimentsDescription)
    compatibleWith(YOUTUBE)
    settings(youTubeSettings, section(YouTubeSettingsPages.Advanced, YouTubeStrings.sectionLayout, AdvancedSettings.disableLayoutExperiments))

    execute {
        bytecode.redirectCalls("org.chromium.net.UrlRequest\$Builder", "addHeader", LayoutExperiments.addHeader)
    }
}
