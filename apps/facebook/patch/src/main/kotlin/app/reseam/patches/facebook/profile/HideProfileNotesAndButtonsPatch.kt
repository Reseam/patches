// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.profile

import app.reseam.facebook.profile.bindings.ProfileMenu
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.ProfileSettings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val hideProfileNotesAndButtons = patch(FacebookPatchStrings.hideProfileNotesAndButtons) {
    description(FacebookPatchStrings.hideProfileNotesAndButtonsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck, bloksNodeFilter)
    settings(
        facebookSettings,
        section(
            FacebookSettingsPages.Profile,
            FacebookStrings.sectionProfile,
            ProfileSettings.hideNotes,
            ProfileSettings.hideGift,
            ProfileSettings.hideMessageButton,
            ProfileSettings.hideAddFriendButton,
            ProfileSettings.hideFollowButton,
            ProfileSettings.hideVerifiedRows,
        ),
    )

    execute {
        menuRowLists.forEach { captureArgumentAs("rows", 1).before { ProfileMenu.removeHidden(capture("rows")) } }
    }
}

// The three-dot menu at the top of your profile, set once per category and once as a flat list.
private val menuRowLists = method("profileMenu") { strings("ProfileActionBarReportingHelper") }
    .points("menuRowLists") { invokeVirtual { params(Type.List); returns(Type.Void) } }
