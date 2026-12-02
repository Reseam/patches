// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("MessageLog")

package app.reseam.messenger.privacy

import android.app.Activity
import android.text.format.DateUtils
import android.widget.LinearLayout
import android.widget.ScrollView
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.postToMainThread
import app.reseam.messenger.settings.MessageSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.runtime.Export
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

private const val LOG_FILE = "reseam_message_log.jsonl"
private const val SHOWN_ENTRIES = 500

private val io = Executors.newSingleThreadExecutor()

private class Entry(val id: String, val chat: String?, val sender: String?, val text: String, val time: Long, val unsent: Boolean)

/** Saves a message as its notification is built, so an unsend can't take it back. Stays on this phone. */
@Export
fun captured(id: String?, text: String?, time: Long, sender: String?, chat: String?) {
    if (!MessageSettings.messageLog.value || id == null || text.isNullOrEmpty() || !attached) return
    write(JSONObject().put("id", id).put("text", text).put("time", time).put("sender", sender).put("chat", chat))
}

@Export
fun unsent(id: String?, unsentTime: Long) {
    if (!MessageSettings.messageLog.value || id == null || unsentTime == 0L || !attached) return
    write(JSONObject().put("id", id).put("unsent", true))
}

@Export
fun show(activity: Activity) {
    io.execute {
        val entries = read()
        postToMainThread { showEntries(activity, entries) }
    }
}

@Export
fun clear() {
    io.execute { file().delete() }
}

private fun showEntries(activity: Activity, entries: List<Entry>) {
    val ui = ReseamPatches.bundle().ui(activity)
    val group = ui.itemGroup()
    entries.forEach { entry ->
        val heading = listOfNotNull(entry.chat?.takeIf { it != entry.sender }, entry.sender).joinToString(" · ")
        val when_ = DateUtils.getRelativeTimeSpanString(entry.time).toString()
        val text = if (entry.unsent) MessengerStrings.unsentMessage(entry.text) else entry.text
        group.add(ui.listItem(text).supporting(listOf(heading, when_).filter { it.isNotEmpty() }.joinToString(" · ")))
    }
    val body = ScrollView(activity).apply { addView(group, LinearLayout.LayoutParams(-1, -2)) }
    ui.dialog()
        .title(MessengerStrings.messageLog)
        .apply { if (entries.isEmpty()) message(MessengerStrings.messageLogEmpty) else view(body) }
        .dismissAction(MessengerStrings.close)
        .show()
}

private fun write(line: JSONObject) {
    io.execute { file().appendText(line.toString() + "\n") }
}

private fun read(): List<Entry> {
    val unsentIds = HashSet<String>()
    val messages = LinkedHashMap<String, JSONObject>()
    if (file().exists()) file().forEachLine { line ->
        val json = runCatching { JSONObject(line) }.getOrNull() ?: return@forEachLine
        val id = json.optString("id")
        if (json.optBoolean("unsent")) unsentIds += id else messages[id] = json
    }
    return messages.values.reversed().take(SHOWN_ENTRIES).map {
        val id = it.getString("id")
        Entry(id, it.optString("chat").ifEmpty { null }, it.optString("sender").ifEmpty { null }, it.getString("text"), it.optLong("time"), id in unsentIds)
    }
}

private fun file() = File(app.filesDir, LOG_FILE)
