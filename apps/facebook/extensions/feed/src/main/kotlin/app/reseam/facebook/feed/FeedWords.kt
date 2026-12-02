// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("FeedWords")

package app.reseam.facebook.feed

import app.reseam.bundle.lines
import app.reseam.facebook.settings.FilterSettings
import app.reseam.runtime.Export
import com.facebook.graphql.modelutil.BaseModelWithTree
import java.util.Locale

// GraphQL models key their fields by the field name's hash.
private val TEXT = "text".hashCode()
private val NAME = "name".hashCode()
private val URL = "url".hashCode()

private var enabled = false

@Export
fun enable() {
    enabled = true
}

private fun field(model: Any?, key: Int): String? = (model as? BaseModelWithTree)?.getCachedString(key)

fun hidesByWords(edge: Any): Boolean {
    if (!enabled) return false
    val words = FilterSettings.hiddenWords.lines
    val people = FilterSettings.hiddenPeople.lines
    val sites = FilterSettings.hiddenSites.lines
    if (words.isEmpty() && people.isEmpty() && sites.isEmpty()) return false
    val story = story(edge) ?: return false
    val text = field(message(story), TEXT)?.lowercase(Locale.ROOT).orEmpty()
    if (words.any { it in text }) return true
    val names = actors(story).orEmpty().mapNotNull { field(it, NAME)?.lowercase(Locale.ROOT) }
    if (people.any { it in names }) return true
    val links = attachments(story).orEmpty().mapNotNull { field(it, URL)?.lowercase(Locale.ROOT) }
    return sites.any { site -> links.any { site in it } }
}

@Export
external fun story(edge: Any): Any?

@Export
external fun message(story: Any): Any?

@Export
external fun actors(story: Any): List<Any?>?

@Export
external fun attachments(story: Any): List<Any?>?
