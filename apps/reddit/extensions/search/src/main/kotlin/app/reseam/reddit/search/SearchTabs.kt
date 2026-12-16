// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SearchTabs")

package app.reseam.reddit.search

import app.reseam.reddit.settings.RedditSettings
import app.reseam.runtime.Export

/** Whether the tab with this [icon] is Ask, the one Reddit marks as AI, and hidden. */
@Export
fun isHidden(icon: Enum<*>?): Boolean = icon?.name == "AI" && RedditSettings.hideAnswers.value
