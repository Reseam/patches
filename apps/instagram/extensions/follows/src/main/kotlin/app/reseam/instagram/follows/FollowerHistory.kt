// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.follows

import android.content.Context
import app.reseam.bundle.jsonObject
import app.reseam.bundle.objects
import app.reseam.bundle.readAtomically
import app.reseam.bundle.writeAtomically
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import org.json.JSONArray
import org.json.JSONObject

internal class FormerFollower(val id: String, val username: String, val noticed: Long)

internal class FollowerHistory(val username: String, private val followers: Map<String, String>, val former: List<FormerFollower>) {
    fun after(current: Map<String, String>, username: String, now: Long): FollowerHistory {
        val lost = followers.filterKeys { it !in current }.map { (id, name) -> FormerFollower(id, name, now) }
        return FollowerHistory(username, current, lost + former.filter { it.id !in current })
    }

    fun toJson(): JSONObject =
        jsonObject(
            "username" to username,
            "followers" to JSONObject(followers),
            "former" to JSONArray(former.map { jsonObject("id" to it.id, "username" to it.username, "noticed" to it.noticed) }),
        )

    companion object {
        fun fromJson(json: JSONObject): FollowerHistory {
            val followers = json.getJSONObject("followers")
            return FollowerHistory(
                json.getString("username"),
                followers.keys().asSequence().associateWith(followers::getString),
                json.getJSONArray("former").objects().map { FormerFollower(it.getString("id"), it.getString("username"), it.getLong("noticed")) },
            )
        }
    }
}

internal class FollowerHistories(context: Context) {
    private val folder = File(context.noBackupFilesDir, "reseam_followers")

    fun all(): List<FollowerHistory> = folder.listFiles().orEmpty().filter { it.extension == "json" }.mapNotNull(::read)

    fun update(accountId: String, username: String, followers: Map<String, String>) {
        val file = File(folder, "$accountId.json")
        val history = read(file) ?: FollowerHistory(username, followers, emptyList())
        file.writeAtomically(history.after(followers, username, System.currentTimeMillis()).toJson().toString())
    }

    fun clear() {
        folder.deleteRecursively()
    }

    private fun read(file: File): FollowerHistory? =
        file.readAtomically().takeIf(String::isNotEmpty)?.let { FollowerHistory.fromJson(JSONObject(it)) }

    companion object {
        val storage: ExecutorService = Executors.newSingleThreadExecutor()
    }
}
