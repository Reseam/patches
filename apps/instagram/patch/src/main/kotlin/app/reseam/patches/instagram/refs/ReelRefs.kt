// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.refs

import app.reseam.instagram.refs.bindings.Reel
import app.reseam.patch.Type
import app.reseam.patch.fieldOfType
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.mediaField
import app.reseam.patches.instagram.core.mediaModel
import app.reseam.patches.instagram.core.signatureCheck

private const val NUMBER = "java.lang.Number"

val reelRefs = patch {
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)

    execute {
        Reel.reelMedia.implement { returnValue(param(0).cast(reelItem).field(itemMedia)) }
        Reel.mediaType.implement { returnValue(mediaField(param(0), "media_type").cast(NUMBER)) }
        Reel.takenAt.implement { returnValue(mediaField(param(0), "taken_at").cast(NUMBER)) }
    }
}

private val reelInserted = method("reelInserted") { strings("ClipsViewerAdapter.onItemInsertedInternal") }

internal val reelItem get() = reelInserted.parameterTypes.first()

internal val itemMedia = fieldTarget("itemMedia") { klass(reelItem).fieldOfType(mediaModel.descriptor).ref }

private val reelsAdapter = method("reelsAdapter") { strings("ClipsViewerAdapter.addClipsItems") }

private val pageSetters = methods("reelsShown") {
    inClass(klass(reelsAdapter.owner))
    params(Type.List, Type.Boolean)
    returns(Type.Void)
}

/** Both ways a page of Reels gets into a viewer, as the first parameter: added to its list or in place of it. */
internal val reelsShown get() = pageSetters.all.also { check(it.isNotEmpty()) { "No list of Reels" } }
