// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.badgevault

import android.content.Context
import app.reseam.bundle.Logger
import app.reseam.bundle.objects
import app.reseam.bundle.openHttp
import app.reseam.bundle.readAtomically
import app.reseam.bundle.writeAtomically
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection.HTTP_NOT_MODIFIED
import java.net.HttpURLConnection.HTTP_OK
import kotlin.concurrent.thread
import org.json.JSONObject

private const val LIST = "https://plugins.obamabot.me/BadgeVault/User/all.json"
private const val TIMEOUT_MS = 10_000

/** [id] is the name of the [image]'s file, which BadgeVault derives from its contents. */
class VaultBadge(val name: String, val image: String) {
    val id = image.substringAfterLast('/').substringBeforeLast('.')
}

/**
 * The badges people registered at BadgeVault. It publishes everyone's in one list, so it doesn't learn whose
 * profile is opened.
 */
object BadgeVault {
    private class Badges(val byUser: Map<String, List<VaultBadge>>) {
        val images = byUser.values.flatten().associate { it.id to it.image }
    }

    @Volatile private var badges = Badges(emptyMap())

    fun of(user: String): List<VaultBadge> = badges.byUser[user].orEmpty()

    fun image(id: String): String? = badges.images[id]

    /** Reads the list saved last time, then replaces it when BadgeVault has a newer one. */
    fun load(context: Context) {
        val saved = File(context.filesDir, "reseam-patches/discord-badge-vault.json")
        thread(name = "Reseam-BadgeVault", isDaemon = true) {
            try {
                saved.readAtomically().takeIf(String::isNotEmpty)?.let { badges = parse(it) }
                refresh(saved)
            } catch (error: IOException) {
                Logger.warn(error) { "BadgeVault failed" }
            }
        }
    }

    private fun refresh(saved: File) = openHttp(LIST) {
        connectTimeout = TIMEOUT_MS
        readTimeout = TIMEOUT_MS
        ifModifiedSince = saved.lastModified()
        when (responseCode) {
            HTTP_OK -> {
                val list = inputStream.bufferedReader().use { it.readText() }
                badges = parse(list)
                saved.writeAtomically(list)
                saved.setLastModified(lastModified)
            }
            HTTP_NOT_MODIFIED -> Unit
            else -> throw IOException("BadgeVault HTTP $responseCode")
        }
    }

    private fun parse(list: String): Badges {
        val users = JSONObject(list)
        return Badges(
            users.keys().asSequence().associateWith { user ->
                users.getJSONArray(user).objects().map { VaultBadge(it.getString("name"), it.getString("badge")) }
            },
        )
    }
}
