// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("CommentSort")

package app.reseam.facebook.comments

import app.reseam.facebook.settings.CommentSettings
import app.reseam.runtime.Export

private val tokens = mapOf(
    "most_relevant" to "RANKED_THREADED_EXPERIMENT_INTENT_V1",
    "newest" to "RECENT_ACTIVITY_INTENT_V1",
    "all" to "CHRONOLOGICAL_UNFILTERED_INTENT_V1",
)

@Export
fun token(token: String?): String? = if (token.isNullOrEmpty()) tokens[CommentSettings.defaultSort.value] ?: token else token
