// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("DislikeUpdates")

package app.reseam.youtube.dislike

import app.reseam.runtime.Export
import java.lang.ref.WeakReference

private class Update(val observer: Any, val outer: Update?) {
    var awaited: ReturnYouTubeDislike? = null
}

private val updating = ThreadLocal<Update?>()

@Export
fun enterUpdate(observer: Any) {
    updating.set(Update(observer, updating.get()))
}

// The wait starts once the element is built, so an update for the votes always comes after it.
@Export
fun exitUpdate() {
    val update = updating.get() ?: return
    updating.set(update.outer)
    val observer = WeakReference(update.observer)
    update.awaited?.votes?.whenComplete { votes, _ -> if (votes != null) observer.get()?.let(::updateAgain) }
}

/** Builds the element [observer] keeps up to date again, as YouTube does when a count it shows changes. */
@Export external fun updateAgain(observer: Any)

/** Builds the element this thread is building again once the votes of [data] arrive. */
internal fun updateWithVotes(data: ReturnYouTubeDislike) {
    if (!data.votes.isDone) updating.get()?.awaited = data
}
