// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.profile

import app.reseam.facebook.profile.bindings.ProfileCounts
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.ProfileSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

private const val PROFILE_FRAGMENT = "com.facebook.timeline.fragment.ProfileFragment"

private val profileFragment = klass(PROFILE_FRAGMENT)

// The profile header is a server layout; its count texts are Bloks node strings, rewritten only while your own profile shows.
val customProfileCounts = patch(FacebookPatchStrings.customProfileCounts) {
    description(FacebookPatchStrings.customProfileCountsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(
        facebookSettings,
        section(FacebookSettingsPages.Profile, FacebookStrings.sectionProfile, ProfileSettings.friendsCount, ProfileSettings.followersCount, ProfileSettings.followingCount),
    )

    execute {
        profileFragment.method("onResume").after { ProfileCounts.shown(call(relationship, thisObject)) }
        profileFragment.method("onPause").after { ProfileCounts.left() }
        nodeAttributeWrites.all.forEach { node ->
            klass(node.owner).method("getString") { params(Type.Int) }.after { returnValue(ProfileCounts.text(result)) }
        }
    }
}

private val relationship = method("profileRelationship") {
    inClass(profileFragment)
    params(PROFILE_FRAGMENT)
    returns("com.facebook.timeline.api.RelationshipType")
}
