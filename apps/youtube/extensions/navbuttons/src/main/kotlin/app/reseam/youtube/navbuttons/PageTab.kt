// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.navbuttons

import app.reseam.bundle.appString
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.core.bytes
import app.reseam.youtube.core.number
import app.reseam.youtube.core.toUrlToken
import app.reseam.youtube.navigation.NavigationBar.NavigationButton
import app.reseam.youtube.settings.YouTubeStrings

private const val TABS = 1
private const val TAB = 58174010
private const val COMMAND = 1
private const val TITLE = 2
private const val SELECTED = 3
private const val CONTENT = 4
private const val ID = 11

private const val SECTION_LIST = 49399797
private const val CONTINUATION = 60487319
private const val BROWSE_REQUEST = 80226972
private const val BROWSE_PARAMS = 3

/** A tab at the top of a page. */
internal class PageTab(encoded: ByteArray) {
    val renderer = checkNotNull(Proto.bytes(encoded, TAB))
    private val fields = Proto.fields(renderer)
    val isSelected = fields.number(SELECTED) == 1L
    val button =
        fields.bytes(COMMAND)
            ?.let { ProtoTree.bytesAt(it, listOf(Endpoints.BROWSE, Endpoints.BROWSE_ID)) }
            ?.let { NavigationButton.fromPage(it.decodeToString()) }
}

/** The tabs YouTube shows next to [home]. It has more, whose pages only its server can name. */
internal fun homeWithFeedTabs(home: PageTab): ByteArray {
    val context = YouTubeContext.applicationContext
    val titled = Proto.replace(home.renderer, mapOf(TITLE to context.appString("home").encodeToByteArray()))
    return Proto.Writer()
        .message(TABS) { bytes(TAB, titled) }
        .message(TABS) {
            feedTab(context.appString("subscriptions"), "FEsubscriptions", "BROWSE_FEED_SUBSCRIPTIONS") { message(109) { number(6, 1) } }
        }
        .message(TABS) { feedTab(context.appString("lc_live_icon_text"), "FElive_mini_app", "BROWSE_FEED_LIVE") }
        .message(TABS) {
            feedTab(YouTubeStrings.tabPodcasts, "FEpodcasts_destination", "BROWSE_FEED_PODCASTS") { message(117) { number(1, 1) } }
        }
        .toByteArray()
}

/** A tab that loads [page] when it is opened. The server expects [options] with some filters. */
private fun Proto.Writer.feedTab(title: String, page: String, filter: String, options: Proto.Writer.() -> Unit = {}) {
    val id = "ATTRIBUTE_FILTER_TYPE_$filter"
    val request =
        Proto.Writer()
            .string(Endpoints.BROWSE_ID, page)
            .string(BROWSE_PARAMS, Proto.Writer().string(2, id).apply(options).toUrlToken())
    message(TAB) {
        message(COMMAND) { message(Endpoints.BROWSE, request) }
        string(TITLE, title)
        message(CONTENT) {
            message(SECTION_LIST) {
                message(2) { message(CONTINUATION) { string(1, Proto.Writer().message(BROWSE_REQUEST, request).toUrlToken()) } }
            }
        }
        string(ID, id)
    }
}
