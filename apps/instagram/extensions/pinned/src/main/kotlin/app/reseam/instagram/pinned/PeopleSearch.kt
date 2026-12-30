// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PeopleSearch")

package app.reseam.instagram.pinned

import android.app.Activity
import app.reseam.instagram.refs.fullName
import app.reseam.instagram.refs.profilePicture
import app.reseam.instagram.refs.userId
import app.reseam.instagram.refs.username
import app.reseam.runtime.Export

internal class FoundPerson(val person: PinnedPerson, val name: String?)

@Export external fun suggestedTargets(session: Any?): List<Any?>?

/** The one person a share target stands for, or null for a group. */
@Export external fun recipient(target: Any?): Any?

@Export external fun recipientId(recipient: Any?): String?

@Export external fun recipientName(recipient: Any?): String?

@Export external fun recipientPicture(recipient: Any?): String?

/** Drops answers to older queries and paces its requests. */
@Export external fun openSearch(activity: Activity, session: Any?, listener: SearchListener): Any?

@Export external fun setQuery(search: Any?, query: String)

@Export external fun results(search: Any?): List<Any?>?

@Export external fun loading(search: Any?): Boolean

@Export external fun loaded(search: Any?): Boolean

@Export
class SearchListener(private val changed: Runnable) {
    @Export
    fun searchChanged() = changed.run()
}

internal fun suggestions(session: Any?): List<FoundPerson> =
    suggestedTargets(session).orEmpty().mapNotNull(::recipient).mapNotNull {
        person(recipientId(it), recipientName(it), recipientPicture(it))?.let { person -> FoundPerson(person, null) }
    }

internal fun people(search: Any?): List<FoundPerson> =
    results(search).orEmpty().mapNotNull { user -> person(user)?.let { FoundPerson(it, fullName(user)) } }

internal fun person(user: Any?): PinnedPerson? = user?.let { person(userId(it), username(it), profilePicture(it)) }

private fun person(id: String?, username: String?, picture: String?): PinnedPerson? =
    if (id.isNullOrEmpty() || username.isNullOrEmpty()) null else PinnedPerson(id, username, picture.orEmpty())
