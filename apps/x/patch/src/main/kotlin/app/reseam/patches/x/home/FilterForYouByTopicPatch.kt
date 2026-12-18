// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.home

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.patches.x.featureswitches.forceFeatureSwitches
import app.reseam.x.settings.HomeSettings
import app.reseam.x.settings.XStrings

val filterForYouByTopic = patch(XPatchStrings.filterForYouByTopic) {
    description(XPatchStrings.filterForYouByTopicDescription)
    compatibleWith(X)
    dependsOn(featureSwitchOverrides)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionHome, HomeSettings.filterForYouByTopic))

    execute {
        // One menu serves both: snooze mode hides the picked topics, without it they are the only ones shown.
        forceFeatureSwitches(
            HomeSettings.filterForYouByTopic,
            "co_timeline_topic_filter_enabled" to "true",
            "co_timeline_snooze_mode_enabled" to "false",
        )
    }
}
