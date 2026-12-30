// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.hidelayout

import app.reseam.youtube.core.Channels.Channel
import app.reseam.youtube.litho.TrackedRenders
import app.reseam.youtube.settings.FilterSettings
import org.json.JSONArray
import org.json.JSONObject

private const val ID = "id"
private const val NAME = "name"
private const val HANDLE = "handle"
private const val PICTURE = "picture"

/** An imported channel has no name until it was asked for. */
internal val Channel.title: String
    get() = name.ifEmpty { id }

internal object BlockedChannels {
    private class Parsed(val text: String, val channels: List<Channel>) {
        val ids = channels.mapTo(HashSet()) { it.id }
    }

    private val renders = TrackedRenders()
    @Volatile private var latest = Parsed("", emptyList())

    private val parsed: Parsed
        get() {
            val text = FilterSettings.blockedChannelList.value
            if (text != latest.text) latest = Parsed(text, channelsIn(text))
            return latest
        }

    val all: List<Channel>
        get() = parsed.channels

    /** Whether a card can be hidden now or later on, by blocking its channel in a menu. */
    val canChange: Boolean
        get() = FilterSettings.blockChannelMenuItem.value || all.isNotEmpty()

    operator fun contains(channelId: String): Boolean = channelId in parsed.ids

    /** Like [contains], for a card that is drawn again when the answer changes. */
    fun hides(channelId: String): Boolean {
        renders.track()
        return channelId in this
    }

    fun add(channels: Collection<Channel>) {
        change { blocked -> channels.filterNot { it.id in this } + blocked }
        renders.renderAgain()
    }

    fun remove(channelId: String) {
        change { blocked -> blocked.filterNot { it.id == channelId } }
        renders.renderAgain()
    }

    fun update(channels: Collection<Channel>) {
        val updated = channels.associateBy { it.id }
        change { blocked -> blocked.map { updated[it.id] ?: it } }
    }

    @Synchronized
    private fun change(edit: (List<Channel>) -> List<Channel>) {
        FilterSettings.blockedChannelList.value = JSONArray(edit(all).map(::json)).toString()
    }

    private fun channelsIn(text: String): List<Channel> {
        if (text.isEmpty()) return emptyList()
        return JSONArray(text).run { List(length()) { getJSONObject(it).run { Channel(getString(ID), getString(NAME), getString(HANDLE), getString(PICTURE)) } } }
    }

    private fun json(channel: Channel): JSONObject =
        JSONObject().put(ID, channel.id).put(NAME, channel.name).put(HANDLE, channel.handle).put(PICTURE, channel.picture)
}
