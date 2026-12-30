// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.profile

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.enumConstant
import app.reseam.patch.patch
import app.reseam.patch.settings.enabledWhile
import app.reseam.patch.settings.gate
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
    settings(xSettings, section(XSettingsPages.Profile, XStrings.sectionProfile, ProfileSettings.allPostsTab, ProfileSettings.openOnAllPosts))

    execute {
        enabledWhile(ProfileSettings.openOnAllPosts, ProfileSettings.allPostsTab)
        forceFeatureSwitches(
            ProfileSettings.allPostsTab,
            "x_lite_profile_combined_posts_highlights_enabled" to "true",
            "x_lite_profile_all_posts_tab_enabled" to "true",
        )
        gate(ProfileSettings.openOnAllPosts) {
            combinedTimeline.before {
                val initial = paramOfType(profileSubTab.descriptor)
                whenEqual(initial, staticField(postsView)) {
                    whenTrue(paramOfType(Type.List).callInterface(Type.List, "contains", "(${Type.Object})Z", staticField(allView))) {
                        initial.assign(staticField(allView))
                    }
                }
            }
        }
    }
}

private val postsView = profileSubTab.enumConstant("Posts")
private val allView = profileSubTab.enumConstant("All")
