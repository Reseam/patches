// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.withheld

import android.util.Base64
import app.reseam.bundle.jsonObject
import org.json.JSONObject

// The shapes built from these match what X sends the Android app, so its Apollo adapters and every screen read a
// recovered post or profile like a normal one. Fields outside a query's selection are skipped.

internal val FxFacet.indices: List<Int>
    get() = listOf(start, end)

internal fun restId(id: String): JSONObject = jsonObject("rest_id" to id)

internal fun flags(names: List<String>): JSONObject = JSONObject(names.associateWith { false })

internal fun relayId(type: String, id: String): String =
    Base64.encodeToString("$type:$id".toByteArray(), Base64.NO_WRAP)
