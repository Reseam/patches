// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.interaction

import app.reseam.instagram.follows.bindings.FollowsYouIndicator
import app.reseam.instagram.settings.FollowSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.descriptor
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.BOOLEAN
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck
import app.reseam.patches.instagram.core.userField

private const val RELATIONSHIP = "com.instagram.api.schemas.RelationshipInfoDict"
private const val PANDO_RELATIONSHIP = "com.instagram.api.schemas.ImmutablePandoRelationshipInfoDict"
private const val USER_DETAIL_VIEW_MODEL = "com.instagram.profile.fragment.UserDetailViewModel"

val followsYou = patch(InstagramPatchStrings.followsYou) {
    description(InstagramPatchStrings.followsYouDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Social, InstagramStrings.sectionSocial, FollowSettings.followsYouIndicator))

    execute {
        FollowsYouIndicator.followedBy.implement {
            val relation = userField(param(0), "friendship_status").cast(RELATIONSHIP)
            whenNotNull(relation) {
                returnValue(relation.callInterface(RELATIONSHIP, pandoFollowedBy.name, "()Ljava/lang/Boolean;"))
            }
            returnNull()
        }

        profileUserChanged.before {
            whenNotNull(param(0)) {
                val user = param(0).cast(profileUserHolder.descriptor).fieldOfType(profileUserHolder.method("<init>").parameterTypes.last())
                FollowsYouIndicator.rememberProfileUser(param(1), user)
            }
        }
        // The header binder gets the profile's view model through one of its parameters.
        val headerContext = profileHeaderBinder.parameterTypes.single { type ->
            bytecode.findClass(type)?.instanceFields?.any { it.fieldType == descriptor(USER_DETAIL_VIEW_MODEL) } == true
        }
        profileFullName.before {
            val viewModel = paramOfType(headerContext).fieldOfType(USER_DETAIL_VIEW_MODEL)
            capture("fullName").assign(FollowsYouIndicator.profileName(capture("fullName"), viewModel, capture("nameView")))
        }
    }
}

// The profile view model receives each new copy of the user it shows.
private val profileUserChanged = method("profileUserChanged") {
    inClass(klass(USER_DETAIL_VIEW_MODEL))
    paramCount(2)
    param(1, USER_DETAIL_VIEW_MODEL)
    returns(Type.Void)
}

private val profileUserHolder = classTarget("profileUserHolder") {
    klass(profileUserChanged.parameterTypes[0]).classDef.superclassChain.first()
}

private val profileHeaderBinder = method("profileHeaderBinder") { strings("bindFullName") }

private val profileFullName = profileHeaderBinder
    .point { string("bindFullName") }
    .next { invokeVirtual { owner("android.widget.TextView"); name("setText") } }
    .captureArgumentAs("nameView", 0, "android.widget.TextView")
    .captureArgumentAs("fullName", 1, Type.CharSequence)

private val pandoFollowedBy = method("pandoFollowedBy") {
    inClass(klass(PANDO_RELATIONSHIP))
    returns(BOOLEAN)
    params()
    literals("followed_by".hashCode().toLong())
}
