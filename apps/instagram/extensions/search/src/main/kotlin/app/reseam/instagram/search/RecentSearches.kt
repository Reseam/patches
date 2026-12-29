// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("RecentSearches")

package app.reseam.instagram.search

import app.reseam.runtime.Export

@Export
fun withEarlier(fromServer: List<Any>, onPhone: List<Any>, limit: Int): List<Any> = (fromServer + onPhone).distinct().take(limit)
