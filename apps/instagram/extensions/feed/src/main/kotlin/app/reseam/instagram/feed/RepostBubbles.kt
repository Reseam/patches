// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("RepostBubbles")

package app.reseam.instagram.feed

import app.reseam.runtime.Export

// A content note is a repost with a text of its own.
private val repostTypes = setOf("REPOSTED_BY", "CONTENT_NOTE")

@Export external fun type(bubble: Any): Any?

@Export
fun withoutReposts(bubbles: List<Any>?): List<Any>? = bubbles?.filterNot { (type(it) as? Enum<*>)?.name in repostTypes }
