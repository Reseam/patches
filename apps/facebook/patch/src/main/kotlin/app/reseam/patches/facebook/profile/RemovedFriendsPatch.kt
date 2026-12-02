// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.profile

import app.reseam.facebook.profile.bindings.RemovedFriends
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.ProfileSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.reserveLocal
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

private const val PAGINABLE_LIST = "com.facebook.graphservice.interfaces.PaginableList"

val removedFriends = patch(FacebookPatchStrings.removedFriends) {
    description(FacebookPatchStrings.removedFriendsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Profile, FacebookStrings.sectionProfile, ProfileSettings.removedFriends))

    execute {
        appEntry { RemovedFriends.init(application) }
        RemovedFriends.isOwnList.implement { returnValue(param(0).cast(friendsSection.owner).field(ownList)) }
        RemovedFriends.friends.implement { returnValue(param(0).cast(pagedLoad.returnType).fieldOfType(PAGINABLE_LIST)) }
        val section = friendsEvents.reserveLocal("friendsSection", Type.Object)
        sectionCast.after { local(section).assign(capture("section")) }
        friendsLoaded.after { RemovedFriends.loaded(local(section), capture("pager")) }
    }
}

// The friends list section, the same for your list and other people's.
private val friendsSection = method("friendsSection") {
    inClass(klass(friendsEvents.owner))
    paramCount(1)
    custom { returnType.startsWith("L") }
}

private val ownList = friendsSection.field("ownFriendsList") { owner(friendsSection.owner); type(Type.Boolean) }

private val friendsEvents = method("friendsEvents") { strings("manage_button_view_tag") }

private val friendsPage = friendsEvents
    .point { string("all_friends_list") }
    .next { invokeStatic { paramCount(4); hasParam(Type.String) } }

private val pagedLoad = friendsPage.callee("friendsPagedLoad")

private val sectionCast = friendsPage.previous { checkCast(friendsSection.owner) }.captureAs("section")

private val friendsLoaded = friendsPage.next { opcode(Opcode.MOVE_RESULT_OBJECT) }.captureAs("pager")
