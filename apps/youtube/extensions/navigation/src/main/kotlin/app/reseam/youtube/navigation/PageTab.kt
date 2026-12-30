// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PageTabs")

package app.reseam.youtube.navigation

import app.reseam.runtime.Export
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.bytes
import app.reseam.youtube.core.decodeUrlToken
import app.reseam.youtube.core.number
import app.reseam.youtube.core.string
import app.reseam.youtube.navigation.NavigationBar.NavigationButton

private const val CHANNEL_ID_PREFIX = "UC"
private const val CHANNEL_CONTENT = 2

/** A tab at the top of a page. */
class PageTab(encoded: ByteArray) {
    val renderer = checkNotNull(Proto.bytes(encoded, RENDERER))
    private val fields = Proto.fields(renderer)
    private val request = fields.bytes(COMMAND)?.let { Proto.bytes(it, Endpoints.BROWSE) }?.let(Proto::fields).orEmpty()
    private val page = request.string(Endpoints.BROWSE_ID)
    val isSelected = fields.number(SELECTED) == 1L
    val button = page?.let(NavigationButton::fromPage)

    /** What a channel's tab shows, such as "videos" or "shorts"; null on other pages. */
    val channelContent: String?
        get() = request.string(Endpoints.BROWSE_PARAMS)
            ?.takeIf { page?.startsWith(CHANNEL_ID_PREFIX) == true }
            ?.let { Proto.string(it.decodeUrlToken(), CHANNEL_CONTENT) }

    companion object {
        const val RENDERER = 58174010
        const val COMMAND = 1
        const val TITLE = 2
        const val CONTENT = 4
        const val ID = 11
        private const val SELECTED = 3
    }
}

@Export external fun encode(tab: Any): ByteArray

@Export external fun decode(tabs: ByteArray): Collection<Any>
