// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PinnedRail")

package app.reseam.instagram.pinned

import android.app.Application
import android.widget.Toast
import app.reseam.bundle.dpToPx
import app.reseam.bundle.postToMainThread
import app.reseam.bundle.showToast
import app.reseam.instagram.callbacks.LithoClick
import app.reseam.instagram.refs.accountId
import app.reseam.instagram.refs.cachedUser
import app.reseam.instagram.refs.mediaId
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.runtime.Export
import java.util.Collections
import java.util.WeakHashMap

private const val BOX_DP = 44
private const val RING_DP = 1.5f

private lateinit var app: Application

private val photos: MutableSet<PinnedPhoto> = Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

@Export
fun init(application: Application) {
    app = application
    onStateChanged = ::showState
}

/** Instagram builds the rail off the main thread. */
@Export
fun shareAdded(rail: Any?, share: Any?) {
    if (share == null || !sharingEnabled(share)) return
    val session = shareSession(share)
    val people = currentPeople(session)
    if (people.isEmpty()) return
    val media = sharedMedia(share)
    val reel = mediaId(media) ?: return
    val box = app.resources.dpToPx(BOX_DP)
    val ring = app.resources.dpToPx(RING_DP)
    for (person in people) {
        val send = ReelSend(reel, person.id)
        val photo = PinnedPhoto(avatar(app, person.picture, PinnedPhoto.photoSize(box), ring), box, send).also(photos::add)
        val click = LithoClick { deliver(send) { sendReel(session, media, person.id, person.username, person.picture) } }
        addButton(rail, photo, shareSize(share), shareMargin(share), InstagramStrings.sendTo(person.username), "reseam_pinned_${person.id}", click)
    }
}

private fun currentPeople(session: Any?): List<PinnedPerson> {
    val account = accountId(session)
    PinnedPeople.renew(account, PinnedPeople.of(account).mapNotNull { person(cachedUser(session, it.id)) })
    return PinnedPeople.of(account)
}

private fun showState(send: ReelSend, state: SendState) {
    postToMainThread { synchronized(photos) { photos.filter { it.send == send } }.forEach(PinnedPhoto::invalidateSelf) }
    if (state == SendState.FAILED) app.showToast(InstagramStrings.reelNotSent, Toast.LENGTH_SHORT)
}
