// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("LocationLabel")

package app.reseam.x.accountlocation

import android.app.Application
import android.content.Context
import android.view.View
import app.reseam.runtime.Export
import app.reseam.x.posts.authorId
import app.reseam.x.posts.authorScreenName

@Export fun init(application: Application) = AccountLocations.init(application)

/** The id of X's stored AboutProfileQuery. Filled in by the patch. */
@Export external fun aboutProfileQueryId(): String

@Export fun create(context: Context): View = LocationView(context)

@Export fun bind(view: View, post: Any?) = (view as LocationView).bind(post?.let(::author))

private fun author(post: Any): Account? {
    val id = authorId(post).takeIf { it != 0L } ?: return null
    return authorScreenName(post)?.let { Account(id.toString(), it) }
}
