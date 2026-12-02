// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("FeedFilter")

package app.reseam.facebook.feed

import app.reseam.bundle.ReseamPatches
import app.reseam.runtime.Export
import app.reseam.runtime.ToggleValue
import java.util.concurrent.ConcurrentHashMap

private val hiddenCategories = ConcurrentHashMap<String, ToggleValue>()
private val hiddenTypes = ConcurrentHashMap<String, ToggleValue>()
private var hiddenRecommendations: ToggleValue? = null

@Export
fun hideCategory(category: String, toggleKey: String, toggleDefault: Boolean) {
    hiddenCategories[category] = ToggleValue(ReseamPatches.NAME, toggleKey, toggleDefault)
}

@Export
fun hideType(typeName: String, toggleKey: String, toggleDefault: Boolean) {
    hiddenTypes[typeName] = ToggleValue(ReseamPatches.NAME, toggleKey, toggleDefault)
}

@Export
fun hideRecommendations(toggleKey: String, toggleDefault: Boolean) {
    hiddenRecommendations = ToggleValue(ReseamPatches.NAME, toggleKey, toggleDefault)
}

@Export
fun hides(edge: Any?): Boolean =
    edge != null && (hiddenBy(hiddenCategories, category(edge)?.name) || hiddenBy(hiddenTypes, typeName(edge)) ||
        hiddenRecommendations?.value == true && isRecommendation(edge) || hidesByWords(edge))

private fun hiddenBy(rules: Map<String, ToggleValue>, key: String?) = key != null && rules[key]?.value == true

@Export
external fun category(edge: Any): Enum<*>?

@Export
external fun typeName(edge: Any): String?

@Export
external fun isRecommendation(edge: Any): Boolean
