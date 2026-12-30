// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.profile

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.urpTimelines
import app.reseam.patches.x.core.xSettings
import app.reseam.x.profile.bindings.ConnectionTabs
import app.reseam.x.profile.bindings.ProfileTabs
import app.reseam.x.settings.ProfileSettings
import app.reseam.x.settings.XStrings

val customizeProfileTabs = patch(XPatchStrings.customizeProfileTabs) {
    description(XPatchStrings.customizeProfileTabsDescription)
    compatibleWith(X)
    settings(
        xSettings,
        section(
            XSettingsPages.Profile,
            XStrings.sectionProfile,
            ProfileSettings.hideRepliesTab,
            ProfileSettings.hideHighlightsTab,
            ProfileSettings.hideArticlesTab,
            ProfileSettings.hideMediaTab,
            ProfileSettings.hideRepostsTab,
            ProfileSettings.hideAffiliatesTab,
            ProfileSettings.hideSubscriptionsTab,
            ProfileSettings.hideLikesTab,
            ProfileSettings.hideExtraFollowerTabs,
        ),
    )

    execute {
        ProfileTabs.subTab.implement {
            returnValue(param(0).cast(profileTab.descriptor).fieldOfType(profileSubTab.descriptor))
        }
        profileTabs.point { type("[${profileTab.descriptor}") }
            .next { invokeStatic { params("[${Type.Object}") } }
            .captureArgumentAs("tabs", 0)
            .before { capture("tabs").assign(ProfileTabs.visible(capture("tabs"))) }
        urpTimelines.after { returnValue(ConnectionTabs.visible(result)) }
        // With x_lite_profile_combined_posts_highlights_enabled, Highlights is a sub-tab grouped into Posts.
        gate(ProfileSettings.hideHighlightsTab) {
            profileTabs.point {
                field { owner(profileSubTab.descriptor); name("Highlights") }
                then { invokeInterface { name("add") } }
            }.skip()
        }
    }
}

internal val profileTab = klass("profileTab") { strings("ProfileTab(type=") }

private val profileTabs = method("profileTabs") { strings("x_lite_profile_combined_posts_highlights_enabled") }

