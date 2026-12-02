// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("DateRange")

package app.reseam.facebook.search

import app.reseam.facebook.settings.SearchSettings
import app.reseam.runtime.Export
import com.facebook.graphservice.interfaces.Tree

// Facebook's month picker already treats this filter as the posts date range.
private const val DATE_POSTED = "rp_creation_time"
private val NAME = "name".hashCode()

@Export
fun opensPicker(filter: Any): Boolean = SearchSettings.dateRange.value && (filter as Tree).getString(NAME) == DATE_POSTED
