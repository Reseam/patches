// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.reels.pinned

import app.reseam.instagram.pinned.bindings.PeopleSearch
import app.reseam.patch.CodeScope
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.proto
import app.reseam.patches.instagram.core.IMAGE_URL
import app.reseam.patches.instagram.core.RECIPIENT
import app.reseam.patches.instagram.core.SHARE_TARGET
import app.reseam.patches.instagram.core.USER_SESSION

private const val SHARE_SHEET_RANKING = "reshare_share_sheet"

internal fun PatchRuntime.implementShareSheetPeople() {
    PeopleSearch.suggestedTargets.implement {
        val ranking = call(rankingClient, param(0).cast(USER_SESSION)).call(rankingOf, string(SHARE_SHEET_RANKING))
        returnValue(ranking.field(rankedTargets))
    }
    PeopleSearch.recipient.implement {
        val recipients = param(0).cast(SHARE_TARGET).field(targetRecipients)
        whenEqual(recipients.size(), int(1)) { returnValue(recipients[int(0)]) }
        returnNull()
    }
    PeopleSearch.recipientId.implement { returnValue(param(0).cast(RECIPIENT).field(recipientId)) }
    PeopleSearch.recipientName.implement { returnValue(param(0).cast(RECIPIENT).field(recipientName)) }
    PeopleSearch.recipientPicture.implement { returnUrl(param(0).cast(RECIPIENT).fieldOfType(IMAGE_URL)) }
}

private fun CodeScope.returnUrl(image: ValueRef) {
    whenNotNull(image) { returnValue(image.callInterface(IMAGE_URL, "getUrl", proto(Type.String))) }
    returnNull()
}

private val filteredRanking = method("filteredRanking") { strings("BanyanClient.getFilteredRanking") }

private val rankingClient = method("rankingClient") { inClass(klass(filteredRanking.owner)); params(USER_SESSION); returns(filteredRanking.owner) }

private val rankingOf = method("rankingOf") { inClass(klass(filteredRanking.owner)); params(Type.String); returns(filteredRanking.returnType) }

private val rankedTargets = method("rankingRead") {
    inClass(klass(filteredRanking.owner))
    returns(filteredRanking.returnType)
    accesses { owner(filteredRanking.returnType); type(Type.List) }
}.point { field { owner(filteredRanking.returnType); type(Type.List) } }
    .field("rankedTargets")

private val targetRecipients = method("targetPicture") { inClass(klass(SHARE_TARGET)); params(); returns(IMAGE_URL) }
    .point { field { type(Type.List) } }
    .field("targetRecipients")

private val recipientCreated = klass(RECIPIENT).method("<init>") { params(IMAGE_URL, Type.String, Type.String) }

private val recipientId = recipientCreated.point { field { type(Type.String) } }.field("recipientId")

private val recipientName = recipientCreated.point { field { type(Type.String) } }.next { field { type(Type.String) } }.field("recipientName")
