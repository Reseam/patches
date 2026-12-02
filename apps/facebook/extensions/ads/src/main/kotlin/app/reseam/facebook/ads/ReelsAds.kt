// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ReelsAds")

package app.reseam.facebook.ads

import app.reseam.runtime.Export

@Export external fun isAd(item: Any): Boolean

@Export fun isAdItem(item: Any?): Boolean = item != null && isAd(item)

@Export fun page(items: Collection<Any?>?): Collection<Any?>? = items?.let { it.withoutAds() ?: it }

@Export fun sectionItems(items: List<Any?>?): List<Any?>? = items?.let { it.withoutAds() ?: it }

/** The items without the ads, or null when there were none, so the caller keeps its own collection. */
private fun Collection<Any?>.withoutAds(): List<Any?>? = filterNot(::isAdItem).takeIf { it.size != size }
