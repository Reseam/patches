// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.profile

import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.patches.x.featureswitches.forceFeatureSwitches
import app.reseam.x.settings.ProfileSettings
import app.reseam.x.settings.XStrings

val allPostsTab = patch(XPatchStrings.allPostsTab) {
    description(XPatchStrings.allPostsTabDescription)
    compatibleWith(X)
    dependsOn(featureSwitchOverrides)
    settings(xSettings, section(XSettingsPages.Profile, XStrings.sectionProfile, ProfileSettings.allPostsTab))

    execute {
        forceFeatureSwitches(
            ProfileSettings.allPostsTab,
            "x_lite_profile_combined_posts_highlights_enabled" to "true",
            "x_lite_profile_all_posts_tab_enabled" to "true",
        )
    }
}
