// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ProfileVideos")

package app.reseam.x.profile

import app.reseam.runtime.Export
import java.lang.ref.WeakReference
import java.util.WeakHashMap

private val timelines = WeakHashMap<Any, WeakReference<Any>>()
private var openedFrom = WeakReference<Any>(null)

/** What [timeline] shows, or null while it loads. */
@Export external fun entries(timeline: Any): List<Any>?

/** The posts of [entry]: several for a thread, none for what isn't a post. */
@Export external fun posts(entry: Any): List<Any>

/** The id of [post] if it has a single video, the only posts X's player takes. Null for ads. */
@Export external fun videoId(post: Any): Any?

@Export fun singleMedia(media: List<Any>): Any? = media.singleOrNull()

/** Remembers a [timeline] by the [source] of its posts. */
@Export
fun track(timeline: Any, source: Any) {
    timelines[source] = WeakReference(timeline)
}

@Export
fun opensFrom(source: Any) {
    openedFrom = WeakReference(source)
}

/** The videos of the tab the post [id] was opened from, or null if that tab doesn't show it. */
@Export
fun videosAround(id: Any): ArrayList<Any>? {
    val shown = openedFrom.get()?.let { timelines[it]?.get() }?.let(::entries) ?: return null
    return shown.flatMap(::posts).mapNotNullTo(ArrayList(), ::videoId).takeIf { id in it }
}
