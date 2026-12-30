// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.pinned

import app.reseam.bundle.jsonObject
import app.reseam.bundle.objects
import app.reseam.instagram.settings.PlaybackSettings
import org.json.JSONArray
import org.json.JSONObject

internal data class PinnedPerson(val id: String, val username: String, val picture: String)

internal object PinnedPeople {
    const val LIMIT = 3

    fun of(account: String): List<PinnedPerson> =
        accounts().optJSONArray(account)?.objects().orEmpty().take(LIMIT).map {
            PinnedPerson(it.getString("id"), it.getString("username"), it.getString("picture"))
        }

    @Synchronized
    fun save(account: String, people: List<PinnedPerson>) {
        val stored = people.map { jsonObject("id" to it.id, "username" to it.username, "picture" to it.picture) }
        PlaybackSettings.pinnedPeople.value = accounts().put(account, JSONArray(stored)).toString()
    }

    /** Stores the names and pictures of [seen] people who are pinned, since a picture's address expires. */
    @Synchronized
    fun renew(account: String, seen: List<PinnedPerson>) {
        val people = of(account)
        val renewed = people.map { pinned -> seen.find { it.id == pinned.id && it.picture.isNotEmpty() } ?: pinned }
        if (renewed != people) save(account, renewed)
    }

    private fun accounts(): JSONObject = PlaybackSettings.pinnedPeople.value.let { if (it.isEmpty()) JSONObject() else JSONObject(it) }
}
