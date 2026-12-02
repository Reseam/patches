// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ShareSheet")

package app.reseam.facebook.links

import app.reseam.facebook.settings.ShareSheetSettings
import app.reseam.runtime.Export
import app.reseam.runtime.ToggleValue
import com.google.common.collect.ImmutableList

private val itemGroups: Map<ToggleValue, Set<String>> = with(ShareSheetSettings) {
    mapOf(
        hideMetaAi to setOf("SHARE_TO_META_AI"),
        hideThreads to setOf("SHARE_TO_THREADS"),
        hideWhatsApp to setOf("OFF_PLATFORM_WHATSAPP", "SEND_AS_WHATSAPP", "SEND_IN_WHATSAPP", "SEND_IN_WHATSAPP_STATUS"),
        hideInstagram to setOf(
            "OFF_PLATFORM_INSTAGRAM", "SEND_IN_INSTAGRAM_DIRECT", "SEND_IN_INSTAGRAM_MESSAGES",
            "SHARE_TO_INSTAGRAM_STORY", "ADD_TO_IG_STORY", "SHARE_STORY_TO_IG",
        ),
        hideMessenger to setOf("OFF_PLATFORM_MESSENGER", "SEND_AS_MESSAGE"),
        hideOtherApps to setOf(
            "SHARE_TO_DISCORD", "SHARE_TO_SNAPCHAT", "OFF_PLATFORM_SNAPCHAT", "OFF_PLATFORM_TWITTER", "SEND_IN_TWITTER",
            "SHARE_TO_TELEGRAM", "SHARE_TO_VIBER", "SHARE_TO_LINE", "SHARE_TO_KAKAO_TALK", "SHARE_TO_ZALO",
            "SHARE_TO_IMO", "SHARE_TO_PINTEREST", "SHARE_TO_REDDIT", "SEND_IN_SMS", "SHARE_TO_HATCH",
        ),
        hideCopyLink to setOf("COPY_LINK", "COPY_LINK_WITH_TIMESTAMP"),
        hideAddToStory to setOf("ADD_TO_STORY", "ADD_TO_STORY_NOW", "ADD_TO_PAGE_STORY"),
        hideGroups to setOf("SHARE_TO_GROUP", "INSTANT_SHARE_TO_GROUP", "GROUPS_REPOST", "SHARE_TO_COMMUNITY_CHAT", "SHARE_TO_CHANNEL"),
        hideSuggestedPeople to setOf(
            "MESSENGER_SUGGESTED_RECIPIENTS_HSCROLL", "MESSENGER_QUICK_CONTACTS_HSCROLL_ITEM",
            "MESSENGER_QUICK_CONTACTS_HSCROLL_SEE_ALL",
        ),
        hideRemix to setOf("REMIX_REEL", "FEED_REMIX"),
        hideWatchTogether to setOf("SHARE_TO_COWATCH", "ADD_VIDEO_TO_COWATCH", "COWATCH_FRIEND_SHORTCUT"),
    )
}

@Export
fun items(items: ImmutableList<Any?>?): ImmutableList<Any?>? {
    if (items == null) return null
    val hidden = itemGroups.filterKeys { it.value }.values.flatten().toSet()
    if (hidden.isEmpty()) return items
    val kept = items.filterNot { (it as? Enum<*>)?.name in hidden }
    return if (kept.size == items.size) items else ImmutableList.copyOf(kept)
}
