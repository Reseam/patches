// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.profile

import app.reseam.instagram.follows.bindings.FollowerPages
import app.reseam.instagram.follows.bindings.FormerFollowers
import app.reseam.instagram.settings.FollowSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.INTEGER
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck
import app.reseam.patches.instagram.core.userField
import app.reseam.patches.instagram.internal.signedInUser
import app.reseam.patches.instagram.refs.userRefs

private const val FOLLOW_LIST = "com.instagram.follow.analytics.FollowListData"
private const val PARCEL = "android.os.Parcel"

val formerFollowers = patch(InstagramPatchStrings.formerFollowers) {
    description(InstagramPatchStrings.formerFollowersDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck, userRefs)
    settings(
        instagramSettings,
        section(InstagramSettingsPages.Social, InstagramStrings.sectionSocial, FollowSettings.rememberFollowers, FollowSettings.formerFollowers),
    )

    execute {
        FollowerPages.followerCount.implement { returnValue(userField(param(0), "follower_count").cast(INTEGER)) }
        onAction(FollowSettings.formerFollowers) { FormerFollowers.show(activity) }
        gate(FollowSettings.rememberFollowers) {
            pageAdded.after {
                val list = thisObject.fieldOfType(FOLLOW_LIST)
                FollowerPages.pageAdded(
                    thisObject.fieldOfType(Type.Context),
                    list.fieldOfType(listType.descriptor),
                    list.field(listOwner),
                    call(signedInUser, thisObject.fieldOfType(USER_SESSION)),
                    thisObject.field(shownUsers),
                    thisObject.fieldOfType(paging).cast(nextPage.owner).field(nextPage),
                )
            }
        }
    }
}

private val rowsShown = method("rowsShown") { strings("follow_list_users_added_to_view") }

private val followList get() = klass(rowsShown.owner)

private val pageAdded = method("pageAdded") {
    inClass(followList)
    calls(rowsShown)
    calls { owner(Type.List); name("addAll") }
    params(Type.List)
    returns(Type.Void)
}

private val shownUsers = pageAdded.point { invokeInterface { name("addAll") } }.writer(0).field("shownUsers")

private val listType = klass("listType") {
    extends("java.lang.Enum")
    strings("FOLLOWERS", "FOLLOWING", "MUTUAL", "SIMILAR")
}

private val listOwner = klass(FOLLOW_LIST).method("writeToParcel")
    .point { invokeVirtual { owner(PARCEL); name("writeString") } }
    .writer(1)
    .field("listOwner")

private val pageReceived = method("pageReceived") {
    strings("fetch_suggested_users_optimized", "follow_list")
    params()
    returns(Type.Object)
}

// The list keeps its paging behind an interface; the class that has it stores the cursor of the next page.
private val nextPage = fieldTarget("nextPage") {
    val listFields = followList.classDef.instanceFields.map { it.fieldType }
    pageReceived.points("storedTexts") { opcode(Opcode.IPUT_OBJECT); field { type(Type.String) } }.all
        .map { it.field() }
        .single { stored -> klass(stored.owner).classDef.interfaces.any(listFields::contains) }
        .ref
}

private val paging get() = followList.classDef.instanceFields.map { it.fieldType }.single(klass(nextPage.owner).classDef.interfaces::contains)
