// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.reels.pinned

import app.reseam.instagram.pinned.bindings.ReelShare
import app.reseam.patch.CodeScope
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.dex.ref
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.reelsShareIcon
import app.reseam.patches.instagram.core.widthSet
import app.reseam.patches.instagram.refs.itemMedia
import app.reseam.patches.instagram.refs.reelItem

internal fun PatchRuntime.implementReelShare() {
    ReelShare.enabled.implement { returnValue(shareStateOf(param(0)).field(sharingEnabled)) }
    ReelShare.session.implement { returnValue(shareOf(param(0)).fieldOfType(USER_SESSION)) }
    ReelShare.media.implement { returnValue(shareStateOf(param(0)).field(shareItem).field(itemMedia)) }
    ReelShare.size.implement { returnValue(shareOf(param(0)).field(shareSize)) }
    ReelShare.margin.implement { returnValue(shareOf(param(0)).field(shareMargin)) }
}

private fun CodeScope.shareOf(share: ValueRef) = share.cast(reelsShareIcon.owner)

private fun CodeScope.shareStateOf(share: ValueRef) = shareOf(share).field(shareState)

private val shareSize = widthSet.writer(1).field("shareSize")

private val shareMargin = fieldTarget("shareMargin") {
    klass(reelsShareIcon.owner).classDef.instanceFields.single { it.fieldType == Type.Long && it.name != shareSize.ref.name }.ref
}

private val shareState = fieldTarget("shareState") {
    klass(reelsShareIcon.owner).classDef.instanceFields.single { state -> fieldsOf(state.fieldType).any { it.fieldType == reelItem } }.ref
}

private val shareItem = fieldTarget("shareItem") { fieldsOf(shareState.ref.fieldType).single { it.fieldType == reelItem }.ref }

private val sharingEnabled = fieldTarget("sharingEnabled") { fieldsOf(shareState.ref.fieldType).single { it.fieldType == Type.Boolean }.ref }

private fun PatchRuntime.fieldsOf(type: String) = bytecode.findClass(type)?.instanceFields.orEmpty()
