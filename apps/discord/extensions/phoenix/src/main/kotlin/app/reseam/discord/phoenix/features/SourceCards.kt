// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Messages
import app.reseam.discord.phoenix.discord.Button
import app.reseam.discord.phoenix.discord.ButtonStyle
import app.reseam.discord.phoenix.discord.Component
import app.reseam.discord.phoenix.discord.ComponentType
import app.reseam.discord.phoenix.discord.Container
import app.reseam.discord.phoenix.discord.Section
import app.reseam.discord.phoenix.discord.TextDisplay
import app.reseam.discord.phoenix.discord.Thumbnail
import app.reseam.discord.phoenix.discord.UnfurledMediaItem
import app.reseam.discord.phoenix.discord.UnfurledMediaItemLoadingState
import java.net.URLDecoder

private val ADD_LINK = Regex("https://reseam\\.app/add/?\\?[^\\s<>]+")
private val SOURCE_URL = Regex("[?&]url=([^&#]+)")
private val SOURCE = Regex("^https?://([^/?#]+)([^?#]*)")
private val GITHUB_REPOSITORY = Regex("^/([\\w.-]+)/([\\w.-]+?)(?:\\.git)?/?$")
private val MARKDOWN = Regex("[\\\\*_~`|#>\\[\\]()-]")
private const val MAX_CARDS = 5
private const val RESEAM_MINT = 0xA2EBBDL
private const val AVATAR_SIZE = 96L

// Messages with Reseam add links get a card per source, as on RN.
internal object SourceCards {
    init {
        Messages.edit { message ->
            val links = ADD_LINK.findAll(message.content).map { it.value }.distinct().take(MAX_CARDS).toList()
            if (links.isEmpty() || message.components.isNotEmpty()) return@edit
            message.components = links.map { Component(card(it).json) }.toMutableList()
            message.embeds.removeAll { it.url in links }
        }
    }
}

private class Source(val name: String, val host: String, val avatar: String?)

private fun source(link: String): Source {
    val url = SOURCE_URL.find(link)?.groupValues?.get(1)?.let { URLDecoder.decode(it, "UTF-8") }.orEmpty()
    val match = SOURCE.find(url)
    val host = match?.groupValues?.get(1) ?: url
    val path = match?.groupValues?.get(2).orEmpty()
    val repository = if (host == "github.com") GITHUB_REPOSITORY.matchEntire(path) else null
    return Source(
        name = repository?.let { "${it.groupValues[1]}/${it.groupValues[2]}" } ?: "$host${path.removeSuffix("/")}",
        host = host,
        avatar = repository?.let { "https://avatars.githubusercontent.com/${it.groupValues[1]}?s=$AVATAR_SIZE" },
    )
}

private fun escape(text: String) = MARKDOWN.replace(text) { "\\${it.value}" }

private fun card(link: String): Container {
    val source = source(link)
    val text = TextDisplay().apply {
        type = ComponentType.TEXT_DISPLAY
        content = "-# Reseam patch source\n**${escape(source.name)}**\n-# ${escape(source.host)}"
    }
    val heading = source.avatar?.let { avatar ->
        Section().apply {
            type = ComponentType.SECTION
            components = mutableListOf(text)
            accessory = Thumbnail().apply {
                type = ComponentType.THUMBNAIL
                spoiler = false
                media = UnfurledMediaItem().apply {
                    url = avatar
                    proxyUrl = avatar
                    width = AVATAR_SIZE
                    height = AVATAR_SIZE
                    contentType = "image/png"
                    loadingState = UnfurledMediaItemLoadingState.LOADED_SUCCESS
                }
            }
        }
    }
    val add = Component().apply {
        type = ComponentType.ACTION_ROW
        components = mutableListOf(
            Component(
                Button().apply {
                    type = ComponentType.BUTTON
                    style = ButtonStyle.LINK
                    label = "Add to Reseam Manager"
                    url = link
                }.json,
            ),
        )
    }
    return Container().apply {
        type = ComponentType.CONTAINER
        accentColor = RESEAM_MINT
        spoiler = false
        components = mutableListOf(Component((heading ?: text).json), add)
    }
}
