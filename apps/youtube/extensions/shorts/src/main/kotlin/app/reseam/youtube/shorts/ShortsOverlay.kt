// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.shorts

import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.core.bytes
import app.reseam.youtube.litho.FilterGroup.ByteArrayFilterGroup
import app.reseam.youtube.settings.AdsSettings
import app.reseam.youtube.settings.ShortsSettings

private val OVERLAY = listOf(1, 168777401, 5, 413471385, 1, 2041)
private val METADATA = listOf(1, 1198)
private val ACTION_BAR = listOf(3, 1092)
private const val INFO_PANEL = 2
private const val ENTRIES = 1

private const val BADGE = 1147
private const val CHANNEL_BAR = 1213
private const val SUBSCRIBE_BUTTON = 3
private const val JOIN_BUTTON = 4
private const val VIDEO_TITLE = 1080
private const val SUGGESTED_ACTION = 1209
private const val PRODUCT_STICKER = 1478
private const val DISCLOSURES = 2225
private const val CAROUSEL = 2252

private const val LIKE_BUTTON = 484585818
private const val SOUND_BUTTON = 462463609
private const val TOGGLE_BUTTON = 479644279
private const val BUTTON = 461054335
private const val BUTTON_ACCESSIBILITY_ID = 17

private val saveIcon = ByteArrayFilterGroup(null, "_bookmark_")

/**
 * The Shorts player overlay as the server sends it: one tree whose view model lists the overlay's parts. RenderNext
 * builds the overlay from that model in native code, where no rule for a component runs, so hidden parts leave here.
 */
internal class ShortsOverlay(private val groups: ShortsFilterGroups) {
    fun withoutHiddenParts(tree: ByteArray): ByteArray =
        ProtoTree.rewriteAt(tree, OVERLAY) { overlay ->
            val panels = if (ShortsSettings.hideShortsInfoPanel.value) Proto.replace(overlay, mapOf(INFO_PANEL to null)) else overlay
            val metadata = ProtoTree.rewriteAt(panels, METADATA) { entries(it, ::metadataItem) }
            ProtoTree.rewriteAt(metadata, ACTION_BAR) { entries(it, ::actionButton) }
        }

    private fun metadataItem(item: List<Proto.Field>, bytes: ByteArray): ByteArray? =
        when {
            item.bytes(CHANNEL_BAR) != null ->
                if (ShortsSettings.hideShortsChannelBar.value) null else ProtoTree.rewriteAt(bytes, listOf(CHANNEL_BAR), ::channelBar)
            item.bytes(VIDEO_TITLE) != null -> bytes.takeUnless { ShortsSettings.hideShortsVideoTitle.value }
            item.bytes(BADGE) != null -> bytes.takeUnless { ShortsSettings.hideShortsAutoDubbedLabel.value }
            item.bytes(DISCLOSURES) != null -> bytes.takeUnless { AdsSettings.hidePaidPromotionLabel.value }
            item.bytes(PRODUCT_STICKER) != null -> bytes.takeUnless { ShortsSettings.hideShortsTaggedProducts.value }
            item.bytes(SUGGESTED_ACTION) != null -> bytes.takeUnless(groups::hidesSuggestedAction)
            item.bytes(CAROUSEL) != null ->
                ProtoTree.rewriteAt(bytes, listOf(CAROUSEL)) { pills -> entries(pills) { _, pill -> pill.takeUnless(groups::hidesCarouselPill) } }
            else -> bytes
        }

    private fun channelBar(bar: ByteArray): ByteArray {
        val hidden = buildMap<Int, ByteArray?> {
            if (ShortsSettings.hideShortsSubscribeButton.value) put(SUBSCRIBE_BUTTON, null)
            if (ShortsSettings.hideShortsJoinButton.value) put(JOIN_BUTTON, null)
        }
        return if (hidden.isEmpty()) bar else Proto.replace(bar, hidden)
    }

    private fun actionButton(button: List<Proto.Field>, bytes: ByteArray): ByteArray? {
        val hidden =
            when {
                button.bytes(LIKE_BUTTON) != null -> ShortsSettings.hideShortsLikeButton.value
                button.bytes(SOUND_BUTTON) != null -> ShortsSettings.hideShortsSoundButton.value
                button.bytes(TOGGLE_BUTTON) != null -> ShortsSettings.hideShortsSaveButton.value && saveIcon.check(bytes).isFiltered
                else ->
                    when (button.bytes(BUTTON)?.let { Proto.string(it, BUTTON_ACCESSIBILITY_ID) }) {
                        COMMENTS_BUTTON -> ShortsSettings.hideShortsCommentsButton.value
                        SHARE_BUTTON -> ShortsSettings.hideShortsShareButton.value
                        REMIX_BUTTON -> ShortsSettings.hideShortsRemixButton.value
                        else -> ShortsSettings.hideShortsAskButton.value && groups.opensAskPanel(bytes)
                    }
            }
        return bytes.takeUnless { hidden }
    }
}

// A list holds its entries in one repeated field, each entry a message with the one field of its kind.
private fun entries(list: ByteArray, visible: (entry: List<Proto.Field>, bytes: ByteArray) -> ByteArray?): ByteArray =
    Proto.rewriteLength(list) { number, entry -> if (number == ENTRIES) visible(Proto.fields(entry), entry) else entry }
