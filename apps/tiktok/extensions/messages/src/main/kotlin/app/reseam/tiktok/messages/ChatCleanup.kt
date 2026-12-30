// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ChatCleanup")

package app.reseam.tiktok.messages

import app.reseam.runtime.Export
import app.reseam.tiktok.settings.MessageSettings

private const val SYSTEM_NOTICE = 1

// TikTok makes these rows on the phone, each with a message type of its own.
private const val PHOTO_SWAP_INTRO = 4050
private const val EMOJI_GAME = 4070
private const val WALLPAPER_INTRO = 4086
private const val PINNED_MESSAGES_INTRO = 4090
private const val CLOSE_FRIEND_NUDGE = 4091
private const val NICKNAME_NUDGE = 4095
private const val LIVE_REACTION_INTRO = 4098

private val SUGGESTION_ROWS =
    setOf(
        PHOTO_SWAP_INTRO,
        EMOJI_GAME,
        WALLPAPER_INTRO,
        PINNED_MESSAGES_INTRO,
        CLOSE_FRIEND_NUDGE,
        NICKNAME_NUDGE,
        LIVE_REACTION_INTRO,
    )

@Export fun withoutHiddenRows(messages: List<Any>): List<Any> = messages.filterNot(::isHidden)

@Export external fun messageType(message: Any): Int

@Export external fun messageScene(message: Any): String?

private fun isHidden(message: Any): Boolean {
    val type = messageType(message)
    val scene = messageScene(message).orEmpty()
    return when {
        type in SUGGESTION_ROWS -> MessageSettings.hideChatSuggestions.value
        scene == "like_notice_push" -> MessageSettings.hideLikeMessages.value
        type != SYSTEM_NOTICE -> false
        scene.startsWith("streak_") -> MessageSettings.hideStreakMessages.value
        scene == "wallpaper_setting_prompt" -> MessageSettings.hideChatSuggestions.value
        else -> false
    }
}
