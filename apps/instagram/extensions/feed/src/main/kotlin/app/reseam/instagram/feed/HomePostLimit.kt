// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("HomePostLimit")

package app.reseam.instagram.feed

import app.reseam.instagram.settings.FeedSettings
import app.reseam.runtime.Export

@Export
fun reached(posts: List<Any>): Boolean = posts.size >= (FeedSettings.homePostLimit.value.toIntOrNull() ?: Int.MAX_VALUE)
