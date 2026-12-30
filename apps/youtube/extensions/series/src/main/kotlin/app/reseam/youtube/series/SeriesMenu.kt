// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SeriesMenu")

package app.reseam.youtube.series

import android.view.Menu
import app.reseam.bundle.postToMainThread
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.core.showToast
import app.reseam.youtube.navigation.BrowsePage
import app.reseam.youtube.navigation.addRow
import app.reseam.youtube.settings.VideoSettings
import app.reseam.youtube.settings.YouTubeStrings
import kotlin.concurrent.thread

@Export
fun addToPageMenu(menu: Menu) {
    if (!VideoSettings.seriesTracker.value) return
    val page = BrowsePage.id ?: return
    if (page == BrowsePage.LIBRARY) {
        menu.addRow(YouTubeStrings.series) { YouTubeContext.mainActivity?.let { SeriesSheet(it).show() } }
        return
    }
    val playlistId = page.takeIf { it.startsWith(BrowsePage.PLAYLIST_PREFIX) }?.removePrefix(BrowsePage.PLAYLIST_PREFIX) ?: return
    menu.addRow(titleFor(playlistId)) { row -> change(playlistId) { row.title = titleFor(playlistId) } }
}

private fun titleFor(playlistId: String): String =
    if (FollowedSeries.find(playlistId) == null) YouTubeStrings.seriesFollow else YouTubeStrings.seriesUnfollow

private fun change(playlistId: String, changed: () -> Unit) = thread {
    val message = when {
        FollowedSeries.find(playlistId) != null -> YouTubeStrings.seriesUnfollowed.also { FollowedSeries.remove(playlistId) }
        FollowedSeries.follow(playlistId) -> YouTubeStrings.seriesFollowed
        else -> YouTubeStrings.seriesUnreadable
    }
    showToast(message)
    postToMainThread(changed)
}
