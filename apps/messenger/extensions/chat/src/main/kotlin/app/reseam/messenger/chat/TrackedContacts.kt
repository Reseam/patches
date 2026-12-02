// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("TrackedContacts")

package app.reseam.messenger.chat

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.text.format.DateUtils
import app.reseam.bundle.ReseamPatches
import app.reseam.messenger.settings.ChatMenuSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.runtime.Export
import org.json.JSONArray
import org.json.JSONObject

private const val PEOPLE = "reseam_tracked_people"
private const val HISTORY = "reseam_tracked_history"
private const val MAX_TRACKED = 50
private const val HISTORY_LENGTH = 200
private const val ONE_TO_ONE = "ONE_TO_ONE:"
private const val USER_KEY = "com.facebook.user.model.UserKey"

private val lastActive = HashMap<String, Boolean>()
private val lastTyping = HashMap<String, Boolean>()

@Export
external fun userIdOf(userKey: Any?): String?

private fun people() = app.getSharedPreferences(PEOPLE, Context.MODE_PRIVATE)

private fun history() = app.getSharedPreferences(HISTORY, Context.MODE_PRIVATE)

// A one-to-one ThreadKey names both people; the viewer's own presence rarely arrives, so both are watched.
private fun idsOf(thread: String): List<String> = thread.removePrefix(ONE_TO_ONE).split(':').filter { it.isNotEmpty() && it != "0" }

internal fun isOneToOne(thread: String) = thread.startsWith(ONE_TO_ONE)

internal fun isTracked(thread: String) = attached && idsOf(thread).any(people()::contains)

/** Starts or stops tracking the person in [thread]; returns whether they are tracked now. */
internal fun toggleTracking(thread: String, name: String?): Boolean {
    val ids = idsOf(thread)
    val track = !isTracked(thread)
    if (track && people().all.size >= MAX_TRACKED) return false
    people().edit().apply { ids.forEach { if (track) putString(it, name.orEmpty()) else remove(it) } }.apply()
    return track
}

private fun tracked(userId: String?): Boolean = userId != null && attached && ChatMenuSettings.trackContacts.value && people().contains(userId)

private fun record(userId: String, entry: JSONObject) {
    val entries = JSONArray(history().getString(userId, "[]"))
    entries.put(entry.put("at", System.currentTimeMillis()))
    while (entries.length() > HISTORY_LENGTH) entries.remove(0)
    history().edit().putString(userId, entries.toString()).apply()
}

/** Records when a tracked person comes online or goes offline, from the presence Messenger already receives. */
@Export
fun presence(userId: String?, active: Boolean, lastActiveMillis: Long) {
    if (!tracked(userId) || lastActive.put(userId!!, active) == active) return
    record(userId, JSONObject().put("active", active).put("lastActive", lastActiveMillis))
}

/** Records when a tracked person starts typing, from the typing broadcast Messenger already receives. */
@Suppress("DEPRECATION")
@Export
fun typing(intent: Intent?, typing: Boolean) {
    val extras = intent?.extras ?: return
    val userId = userIdOf(extras.keySet().firstNotNullOfOrNull { key -> extras.get(key)?.takeIf { it.javaClass.name == USER_KEY } })
    if (!tracked(userId) || lastTyping.put(userId!!, typing) == typing || !typing) return
    record(userId, JSONObject().put("typing", true))
}

@Export
fun showTracked(activity: Activity) {
    val ui = ReseamPatches.bundle().ui(activity)
    val tracked = if (attached) people().all.map { (id, name) -> id to (name as? String).orEmpty() } else emptyList()
    if (tracked.isEmpty()) {
        ui.dialog().title(MessengerStrings.trackedPeople).message(MessengerStrings.trackedEmpty).dismissAction(MessengerStrings.close).show()
        return
    }
    val labels = tracked.map { (_, name) -> name.ifEmpty { MessengerStrings.unnamedChat } }.toTypedArray<CharSequence?>()
    ui.dialog().title(MessengerStrings.trackedPeople).choices(labels, -1) { index -> showHistory(activity, tracked[index].first, labels[index].toString()) }
        .dismissAction(MessengerStrings.close).show()
}

private fun showHistory(activity: Activity, id: String, name: String) {
    val entries = JSONArray(history().getString(id, "[]"))
    val lines = (entries.length() - 1 downTo 0).map { entries.getJSONObject(it) }.joinToString("\n") {
        val time = DateUtils.formatDateTime(activity, it.getLong("at"), DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME)
        when {
            it.optBoolean("typing") -> MessengerStrings.trackedTyping(time)
            it.getBoolean("active") -> MessengerStrings.trackedOnline(time)
            else -> MessengerStrings.trackedOffline(time)
        }
    }
    ReseamPatches.bundle().ui(activity).dialog().title(name).message(lines.ifEmpty { MessengerStrings.trackedNothingYet })
        .dismissAction(MessengerStrings.close)
        .action(MessengerStrings.trackedClear) { history().edit().remove(id).apply() }
        .show()
}
