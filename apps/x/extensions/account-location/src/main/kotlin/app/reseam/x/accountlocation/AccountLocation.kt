// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.accountlocation

import app.reseam.bundle.jsonObject
import org.json.JSONObject

/** Where X says an account is based: a country or region, by its English name. */
internal data class AccountLocation(val place: String, val isAccurate: Boolean) {
    fun toJson(): JSONObject = jsonObject("place" to place, "accurate" to isAccurate)

    companion object {
        fun fromJson(json: JSONObject) = AccountLocation(json.getString("place"), json.getBoolean("accurate"))
    }
}

/** A post's author: X's id for the account, and its handle, which the community cache goes by. */
internal data class Account(val id: String, val handle: String) {
    val key: String get() = handle.lowercase()
}
