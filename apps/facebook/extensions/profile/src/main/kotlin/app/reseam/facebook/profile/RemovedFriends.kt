// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("RemovedFriends")

package app.reseam.facebook.profile

import android.app.AlertDialog
import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import app.reseam.bundle.postToMainThread
import app.reseam.bundle.resumedActivity
import app.reseam.bundle.trackResumedActivity
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.ProfileSettings
import app.reseam.runtime.Export
import com.facebook.graphservice.interfaces.PaginableList
import com.facebook.graphservice.interfaces.Tree

private val ID = "id".hashCode()
private val NAME = "name".hashCode()
private const val KEY = "friends"

private lateinit var preferences: SharedPreferences

@Export external fun isOwnList(section: Any): Boolean

@Export external fun friends(pager: Any): PaginableList?

@Export
fun init(application: Application) {
    preferences = application.getSharedPreferences("reseam_friends", Context.MODE_PRIVATE)
    trackResumedActivity(application)
}

// The list arrives page by page; only the last page holds everyone, so the snapshot waits for it.
@Export
fun loaded(section: Any, pager: Any) {
    if (!ProfileSettings.removedFriends.value || !isOwnList(section)) return
    val list = friends(pager)?.takeUnless { it.hasNextPage() } ?: return
    val now = list.underlyingList().filterIsInstance<Tree>().mapNotNull { friend ->
        friend.getString(ID)?.let { it to (friend.getString(NAME) ?: it) }
    }.toMap()
    if (now.isEmpty()) return
    val before = preferences.getStringSet(KEY, emptySet()).orEmpty()
        .associate { it.substringBefore('\t') to it.substringAfter('\t') }
    preferences.edit().putStringSet(KEY, now.map { (id, name) -> "$id\t$name" }.toSet()).apply()
    val gone = (before - now.keys).values.sorted()
    if (gone.isEmpty()) return
    postToMainThread {
        val activity = resumedActivity()?.takeUnless { it.isFinishing } ?: return@postToMainThread
        AlertDialog.Builder(activity)
            .setTitle(FacebookStrings.removedFriendsTitle)
            .setMessage(gone.joinToString("\n"))
            .setPositiveButton(FacebookStrings.removedFriendsOk, null)
            .show()
    }
}
