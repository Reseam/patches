// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.reels.pinned

import app.reseam.instagram.pinned.bindings.PinnedInstagram
import app.reseam.instagram.pinned.bindings.ReelSends
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.descriptor
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.proto
import app.reseam.patches.instagram.core.IMAGE_URL
import app.reseam.patches.instagram.core.RECIPIENT
import app.reseam.patches.instagram.core.SHARE_TARGET
import app.reseam.patches.instagram.core.SIMPLE_IMAGE_URL
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.mediaModel

private const val SEARCH_CONTEXT = "com.instagram.search.common.analytics.SearchContext"

internal fun PatchRuntime.implementSending() {
    PinnedInstagram.sendReel.implement {
        val url = newInstance(SIMPLE_IMAGE_URL, proto(Type.Void, Type.String), param(4))
        val recipient = newInstance(RECIPIENT, proto(Type.Void, IMAGE_URL, Type.String, Type.String), url, param(2), param(3))
        val target = newInstance(SHARE_TARGET, proto(Type.Void, RECIPIENT), recipient)
        call(sendMedia, nullObject, param(0).cast(USER_SESSION), param(1).cast(mediaModel.descriptor), target, string("clips_viewer"), nullObject, nullObject)
        returnVoid()
    }

    ReelSends.retry.implement {
        param(0).cast(messageQueued.owner).call(messageRetried, nullObject, param(1))
        returnVoid()
    }

    messageQueued.before { ReelSends.queued(thisObject, param(0).field(messageId)) }
    messageStateSet.before { ReelSends.changed(param(0).field(messageId), param(1).cast(messageState.owner).field(messageState)) }
}

private val sendMedia = method("sendMedia") {
    calls { paramCount(11); hasParam(SHARE_TARGET); hasParam(SEARCH_CONTEXT); returns(Type.Void) }
    hasParam(USER_SESSION)
    hasParam(SHARE_TARGET)
}

private val messageQueued = method("messageQueued") { strings("MutationManager.dispatch") }

private val messageId = messageQueued.point { field { owner(messageQueued.parameterTypes.single()); type(Type.String) } }.field("messageId")

private val sendFailed = method("sendFailed") {
    inClass(klass(messageQueued.owner))
    strings("upload_failed_transient", "upload_failed_permanent")
}

private val messageRetried = method("messageRetried") {
    inClass(klass(messageQueued.owner))
    strings("upload_failed_permanent")
    paramCount(2)
    returns(Type.Void)
}

private val messageStateStored = sendFailed.point {
    invokeVirtual { paramCount(2); hasParam(messageQueued.parameterTypes.single()); returns(Type.Boolean) }
}.callee("messageStateStored")

/** Every change of a message's state ends here: queued, tried again, sent or failed. */
private val messageStateSet = messageStateStored.point {
    invokeStatic { paramCount(2); hasParam(messageQueued.parameterTypes.single()); returns(Type.Void) }
}.callee("messageStateSet")

private val messageState = method("messageStateLogged") { inClass(klass(messageQueued.owner)); strings("lifecycle_state") }
    .point { string("lifecycle_state") }
    .next { field { type(Type.String) } }
    .field("messageState")
