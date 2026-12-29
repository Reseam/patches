// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("BookmarkFolders")

package app.reseam.x.bookmarks

import android.content.Context
import app.reseam.runtime.Export
import app.reseam.x.api.register
import app.reseam.x.settings.ProfileSettings

private const val FOLDERS_FEATURE = "subscriptions_feature_1002"

@Volatile private var hasPremiumFolders = false

/** Accounts with folders on X's server keep using those. */
internal val keepsFolders: Boolean
    get() = ProfileSettings.bookmarkFolders.value && !hasPremiumFolders

@Export
fun init(context: Context) {
    FolderStore.init(context)
    register(FolderResponder)
    register(RemovedBookmarks)
}

@Export
fun unlockFolders(feature: String, hasFeature: Boolean): Boolean {
    if (feature != FOLDERS_FEATURE) return hasFeature
    hasPremiumFolders = hasFeature
    return hasFeature || ProfileSettings.bookmarkFolders.value
}
