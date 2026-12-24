// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.history

import android.content.Context
import app.reseam.bundle.objects
import app.reseam.bundle.readAtomically
import app.reseam.bundle.strings
import app.reseam.bundle.writeAtomically
import app.reseam.discord.settings.DiscordSettings
import java.io.File
import java.util.concurrent.Executors
import org.json.JSONArray
import org.json.JSONObject

private const val MAX_MESSAGES = 1000

/**
 * The deleted messages kept and the earlier versions of edited ones, saved so either of Discord's clients
 * shows them after a restart. Kept messages are Discord's API JSON, so a client can put one back into the
 * history it loads.
 */
class MessageArchive private constructor(private val file: File) {
    private val kept = LinkedHashMap<String, JSONObject>()
    private val edits = LinkedHashMap<String, List<String>>()
    private val writer = Executors.newSingleThreadExecutor()

    private val savesKept get() = !DiscordSettings.forgetDeletedOnRestart.value

    init {
        file.readAtomically().takeIf(String::isNotEmpty)?.let(::JSONObject)?.let { saved ->
            saved.getJSONObject("edits").let { all -> all.keys().forEach { edits[it] = all.getJSONArray(it).strings() } }
            // Cancelled uploads, which earlier versions kept, have a state, as no message from Discord does.
            if (savesKept) saved.getJSONArray("kept").objects().filterNot { it.has("state") }.forEach { kept[it.getString("id")] = it } else save()
        }
    }

    @Synchronized
    fun keep(message: JSONObject) {
        val id = message.getString("id")
        kept.remove(id)
        kept[id] = JSONObject(message.toString())
        trim(kept)
        save()
    }

    @Synchronized
    fun isKept(id: String) = id in kept

    @Synchronized
    fun kept(channel: String): List<JSONObject> = kept.values.filter { it.getString("channel_id") == channel }.map { JSONObject(it.toString()) }

    /** The message's earlier versions, oldest first. */
    @Synchronized
    fun edits(id: String): List<String> = edits[id].orEmpty()

    @Synchronized
    fun setEdits(id: String, earlier: List<String>) {
        edits.remove(id)
        edits[id] = earlier
        trim(edits)
        save()
    }

    // What was kept belongs to the account that saw it.
    @Synchronized
    fun clear() {
        kept.clear()
        edits.clear()
        save()
    }

    @Synchronized
    fun snapshot(): JSONObject = JSONObject()
        .put("kept", JSONArray(kept.values))
        .put("edits", JSONObject().apply { edits.forEach { (id, earlier) -> put(id, JSONArray(earlier)) } })

    private fun trim(map: LinkedHashMap<String, *>) {
        while (map.size > MAX_MESSAGES) map.remove(map.keys.first())
    }

    private fun save() {
        val text = snapshot().apply { if (!savesKept) put("kept", JSONArray()) }.toString()
        writer.execute { file.writeAtomically(text) }
    }

    companion object {
        @Volatile private var instance: MessageArchive? = null

        fun of(context: Context): MessageArchive = instance ?: synchronized(this) {
            instance ?: MessageArchive(File(context.filesDir, "reseam-patches/discord-message-archive.json")).also { instance = it }
        }
    }
}
