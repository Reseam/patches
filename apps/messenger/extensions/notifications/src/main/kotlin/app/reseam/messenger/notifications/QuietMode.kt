// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("QuietMode")

package app.reseam.messenger.notifications

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import app.reseam.bundle.ReseamPatches
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.NotificationSettings
import app.reseam.runtime.Export
import java.time.LocalTime
import java.util.concurrent.TimeUnit

private const val CHANNEL = "reseam_quiet_mode"
private const val PREFERENCES = "reseam_quiet_mode"
private const val BREAK_END = "break_end"
private const val UNTIL_ENDED = Long.MAX_VALUE

private val breakMinutes = listOf(15, 60, 120, 480)

/** The notification as it is, or a copy on a channel that never makes a sound while a break or the night lasts. */
@Export
fun notification(notification: Notification): Notification {
    if (!quiet()) return notification
    val manager = app.getSystemService(NotificationManager::class.java)
    if (manager.getNotificationChannel(CHANNEL) == null) {
        manager.createNotificationChannel(NotificationChannel(CHANNEL, MessengerStrings.quietMode, NotificationManager.IMPORTANCE_LOW))
    }
    return Notification.Builder.recoverBuilder(app, notification).setChannelId(CHANNEL).build()
}

/** Whether an incoming call should arrive without ringing or vibrating. */
@Export
fun silentCall(): Boolean = NotificationSettings.quietCalls.value || attached && quiet()

@Export
fun takeBreak(activity: Activity) {
    val labels = breakMinutes.map { if (it < 60) MessengerStrings.quietMinutes(it) else MessengerStrings.quietHours(it / 60) } +
        MessengerStrings.quietUntilEnded + MessengerStrings.quietEndBreak
    ReseamPatches.bundle().ui(activity).dialog()
        .title(MessengerStrings.takeBreak)
        .choices(labels.toTypedArray(), -1) { index ->
            val end = when (index) {
                in breakMinutes.indices -> System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(breakMinutes[index].toLong())
                breakMinutes.size -> UNTIL_ENDED
                else -> 0L
            }
            preferences().edit().putLong(BREAK_END, end).apply()
        }
        .show()
}

private fun quiet(): Boolean = System.currentTimeMillis() < preferences().getLong(BREAK_END, 0) || night()

private fun night(): Boolean {
    if (!NotificationSettings.quietEveryNight.value) return false
    val from = time(NotificationSettings.quietFrom.value) ?: return false
    val until = time(NotificationSettings.quietUntil.value) ?: return false
    val now = LocalTime.now()
    return if (from <= until) now in from..until else now >= from || now <= until
}

private fun time(text: String): LocalTime? = runCatching { LocalTime.parse(text.trim()) }.getOrNull()

private fun preferences() = app.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
