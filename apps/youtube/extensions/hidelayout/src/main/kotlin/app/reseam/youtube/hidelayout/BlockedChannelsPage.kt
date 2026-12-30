// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("BlockedChannelsPage")

package app.reseam.youtube.hidelayout

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.widget.LinearLayout
import app.reseam.bundle.postToMainThread
import app.reseam.runtime.Export
import app.reseam.runtime.ui.Icons
import app.reseam.runtime.ui.ListItem
import app.reseam.youtube.controls.SearchPage
import app.reseam.youtube.core.Channels
import app.reseam.youtube.core.Channels.Channel
import app.reseam.youtube.settings.YouTubeStrings
import kotlin.concurrent.thread

private const val PICTURE_DP = 40f
private const val EDGE_DP = 16f
private const val TYPING_PAUSE_MILLIS = 300L
private const val ASKED_TOGETHER = 20

@Export fun showBlockedChannels(activity: Activity) = ChannelsScreen(activity).show()

private sealed interface Search {
    data object None : Search

    data object Running : Search

    data object Failed : Search

    class Found(val channels: List<Channel>) : Search
}

private class ChannelsScreen(private val activity: Activity) {
    private val page = SearchPage(activity, YouTubeStrings.blockedChannels, YouTubeStrings.searchChannels, ::search)
    private val ui = page.ui
    private val typing = Handler(Looper.getMainLooper())
    private var query = ""
    private var search: Search = Search.None

    fun show() {
        render()
        page.show()
        completeImported()
    }

    private fun search(text: String) {
        query = text
        typing.removeCallbacksAndMessages(null)
        search = if (text.isEmpty()) Search.None else Search.Running
        render()
        if (text.isNotEmpty()) typing.postDelayed({ thread { find(text) } }, TYPING_PAUSE_MILLIS)
    }

    private fun find(text: String) {
        val found = Channels.search(text)
        postToMainThread {
            if (query != text) return@postToMainThread
            search = if (found == null) Search.Failed else Search.Found(found)
            render()
        }
    }

    private fun completeImported() = thread {
        BlockedChannels.all.filter { it.name.isEmpty() }.chunked(ASKED_TOGETHER).forEach { channels ->
            BlockedChannels.update(channels.mapNotNull { Channels.channel(it.id) })
            postToMainThread(::render)
        }
    }

    private fun render() {
        page.clear()
        val blocked = BlockedChannels.all.filter { it.name.contains(query, ignoreCase = true) || it.handle.contains(query, ignoreCase = true) }
        page.section(YouTubeStrings.blockedChannels, blocked, ::blockedRow)
        when (val search = search) {
            Search.None -> if (blocked.isEmpty()) page.message(YouTubeStrings.searchToBlock)
            Search.Running -> page.message(YouTubeStrings.searchingChannels)
            Search.Failed -> page.message(YouTubeStrings.channelSearchFailed)
            is Search.Found -> {
                val others = search.channels.filter { it.id !in BlockedChannels }
                page.section(YouTubeStrings.channelSearchResults, others, ::foundRow)
                if (others.isEmpty() && blocked.isEmpty()) page.message(YouTubeStrings.channelNotFound)
            }
        }
    }

    private fun blockedRow(channel: Channel): ListItem =
        row(channel).trailing(ui.iconButton(Icons.CLOSE, ui.colors.onSurfaceVariant, "${YouTubeStrings.unblock}, ${channel.title}") { change { BlockedChannels.remove(channel.id) } })

    private fun foundRow(channel: Channel): ListItem {
        val block = { change { BlockedChannels.add(listOf(channel)) } }
        return row(channel)
            .trailing(ui.iconButton(Icons.PLUS, ui.colors.onSurfaceVariant, "${YouTubeStrings.block}, ${channel.name}") { block() })
            .onClick { block() }
    }

    private fun change(edit: () -> Unit) {
        edit()
        render()
    }

    private fun row(channel: Channel): ListItem {
        val size = ui.px(PICTURE_DP)
        return ui.listItem(channel.title).supporting(channel.handle).apply {
            addView(ChannelPicture(activity, channel.picture, ui.colors.surfaceContainerHigh), 0, LinearLayout.LayoutParams(size, size).apply { marginEnd = ui.px(EDGE_DP) })
        }
    }
}
