// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("FeedSound")

package app.reseam.facebook.media

import app.reseam.runtime.Export

// Your taps, gestures and volume keys, and opening a video, whose sound Facebook hands back to the feed
// as it closes. Facebook's own reasons, such as a new session restoring the last sound, leave the feed muted.
private val yours = setOf(
    "BY_USER",
    "BY_USER_GESTURE",
    "BY_ANDROID",
    "BY_INLINE_FULLSCREEN_TRANSITION",
    "BY_INLINE_WARION_TRANSITION",
    "BY_GROOT_ROTATE_TO_RVP_FULLSCREEN",
)

@Export
fun sound(reason: Enum<*>?, on: Boolean): Boolean = on && reason?.name in yours
