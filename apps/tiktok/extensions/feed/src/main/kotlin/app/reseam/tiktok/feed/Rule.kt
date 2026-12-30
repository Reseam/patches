// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.tiktok.feed

import com.ss.android.ugc.aweme.feed.model.Aweme
import org.json.JSONObject

// Aweme types, as TikTok's own isLive, isPhotoMode, isImage and isCard compare them.
private const val TYPE_LIVE = 101
private const val TYPE_PHOTO_MODE = 150
private const val TYPE_IMAGE = 2
private val TYPE_CARDS = setOf(104, 105)

// The types TikTok's own AnchorBizUtils counts as shop anchors.
private val SHOP_ANCHOR_TYPES = setOf(6, 33, 35)

// How TikTok marks AI-made short dramas, which it labels without an AIGC label type.
private const val AI_SHORT_DRAMA = "short_drama_aigc"

internal enum class Rule(val matches: (Aweme) -> Boolean) {
    ADS({ it.isAd || it.isSoftAd }),
    LIVE({ it.awemeType == TYPE_LIVE }),
    PHOTOS({ it.awemeType == TYPE_PHOTO_MODE || it.awemeType == TYPE_IMAGE }),
    SHOP({ aweme ->
        aweme.productsCount > 0 ||
            aweme.isLiveHasProduct ||
            aweme.anchors?.any { it?.type in SHOP_ANCHOR_TYPES } == true ||
            isShopVideo(aweme.anchorsExtras)
    }),
    AI_GENERATED({ aweme ->
        aweme.aigcInfo?.let { it.createByAI || it.aigcLabelType != 0 } == true ||
            aweme.moderationAigcInfo?.let {
                it.isSuspectedAI || it.moderationCreatorSegment == AI_SHORT_DRAMA
            } == true
    }),
    PAID_PARTNERSHIPS({ (it.commerceVideoAuthInfo?.brandedContentType ?: 0L) != 0L }),
    SERIES({ it.isPaidContent || !it.mixInfo?.mixId.isNullOrEmpty() }),
    SHORT_DRAMAS({ aweme ->
        aweme.mPaidContentInfo?.let {
            it.isLimitedFreeShortDrama ||
                !it.miniDramaInfo.isNullOrEmpty() ||
                !it.episodeNumber.isNullOrEmpty()
        } == true
    }),
    SUBSCRIBER_ONLY({ it.isSubOnlyVideo }),
    STORIES({ it.isTikTokStory }),
    CARDS({ it.awemeType in TYPE_CARDS }),
    VERIFIED({ aweme ->
        aweme.author?.let {
            !it.customVerify.isNullOrEmpty() || !it.enterpriseVerifyReason.isNullOrEmpty()
        } == true
    }),
}

private fun isShopVideo(anchorsExtras: String?): Boolean =
    !anchorsExtras.isNullOrBlank() &&
        runCatching { JSONObject(anchorsExtras).optInt("is_ec_video") == 1 }.getOrDefault(false)
