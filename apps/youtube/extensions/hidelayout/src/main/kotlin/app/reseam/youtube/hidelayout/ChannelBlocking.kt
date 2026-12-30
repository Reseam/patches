// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.hidelayout

import app.reseam.bundle.postToMainThread
import app.reseam.youtube.controls.showSnackbar
import app.reseam.youtube.core.Channels
import app.reseam.youtube.core.Channels.Channel
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.core.showToast
import app.reseam.youtube.settings.YouTubeStrings
import kotlin.concurrent.thread

/** Calls [changed] once the channel is blocked, and again when the user takes it back. */
internal fun blockChannel(channelId: String, changed: () -> Unit = {}) = thread {
    val channel = Channels.channel(channelId) ?: Channel(channelId)
    BlockedChannels.add(listOf(channel))
    postToMainThread {
        changed()
        val activity = YouTubeContext.mainActivity ?: return@postToMainThread
        showSnackbar(activity, YouTubeStrings.channelBlocked(channel.title), YouTubeStrings.undo) {
            BlockedChannels.remove(channel.id)
            changed()
        }
    }
}

internal fun blockingTitle(channelId: String): String =
    if (channelId in BlockedChannels) YouTubeStrings.unblockChannel else YouTubeStrings.blockChannel

internal fun switchBlocking(channelId: String, changed: () -> Unit = {}) {
    if (channelId in BlockedChannels) {
        unblockChannel(channelId)
        changed()
    } else blockChannel(channelId, changed)
}

private fun unblockChannel(channelId: String) {
    val channel = BlockedChannels.all.first { it.id == channelId }
    BlockedChannels.remove(channelId)
    showToast(YouTubeStrings.channelUnblocked(channel.title))
}
