// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ThumbnailProgress")

package app.reseam.youtube.hidelayout

import app.reseam.runtime.Export
import app.reseam.runtime.ToggleValue
import app.reseam.youtube.litho.Card
import app.reseam.youtube.litho.CardFacts
import app.reseam.youtube.litho.Filter
import app.reseam.youtube.navigation.BrowsePage
import app.reseam.youtube.settings.PlayerControlsSettings

@Export
class ThumbnailProgressFilter : Filter() {
    init {
        Card.entries.forEach { card -> addTreeRewrite(card.tree) { if (hidesProgress(it)) card.withoutProgress(it) else it } }
    }
}

private val places =
    with(PlayerControlsSettings) { listOf(hideProgressInHome, hideProgressInSubscriptions, hideProgressInSearch, hideProgressInChannels) }

private fun hidesProgress(tree: ByteArray): Boolean = places.any { it.value } && settingFor(CardFacts.originPage[tree])?.value == true

/** For a video that is not an element, and does not say what page it was sent for. */
@Export fun hidesProgressHere(): Boolean = PlayerControlsSettings.hideSeekbarThumbnail.value || settingFor(shownPage)?.value == true

private fun settingFor(page: String?): ToggleValue? =
    when {
        page == null -> PlayerControlsSettings.hideProgressInSearch
        page == BrowsePage.SUBSCRIPTIONS -> PlayerControlsSettings.hideProgressInSubscriptions
        page.startsWith(BrowsePage.CHANNEL_PREFIX) || page.startsWith(BrowsePage.PLAYLIST_PREFIX) -> PlayerControlsSettings.hideProgressInChannels
        BrowsePage.isOwnList(page) -> null
        else -> PlayerControlsSettings.hideProgressInHome
    }
