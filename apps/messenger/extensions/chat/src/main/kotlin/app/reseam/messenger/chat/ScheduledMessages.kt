// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ScheduledMessages")

package app.reseam.messenger.chat

import android.app.Activity
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.text.format.DateFormat
import android.text.format.DateUtils
import android.widget.LinearLayout
import android.widget.Toast
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.findActivity
import app.reseam.bundle.showToast
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.runtime.Export
import org.json.JSONObject
import java.util.Calendar
import java.util.concurrent.TimeUnit

private const val PREFERENCES = "reseam_scheduled_messages"
private const val MAX_WAITING = 50
private const val SEND = "app.reseam.messenger.SEND_SCHEDULED"
private const val MESSAGE_ID = "id"
private val MIN_DELAY = TimeUnit.MINUTES.toMillis(1)

private class Scheduled(val id: Int, val thread: String, val chat: String, val text: String, val at: Long)

private fun preferences() = app.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

private fun all(): List<Scheduled> = preferences().all.mapNotNull { (id, value) ->
    runCatching {
        val json = JSONObject(value as String)
        Scheduled(id.toInt(), json.getString("thread"), json.optString("chat"), json.getString("text"), json.getLong("at"))
    }.getOrNull()
}.sortedBy { it.at }

/** Arms every waiting message again, as alarms don't survive a reboot or an update. */
@Export
fun rearm() {
    if (!attached) return
    all().filter { it.at > System.currentTimeMillis() }.forEach(::arm)
}

/** Sends a message when its alarm fires, and arms the waiting ones again after a reboot or an update. */
@Export
class ScheduledSends : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != SEND) return rearm()
        val message = all().firstOrNull { it.id == intent.getIntExtra(MESSAGE_ID, -1) } ?: return
        sendLater(chatIntent(message.thread), message.text)
        preferences().edit().remove(message.id.toString()).apply()
    }
}

/** Opens the dialog to write a message for [thread] and pick when it goes out. */
internal fun compose(context: Context, thread: String, chat: String) {
    val activity = context.findActivity() ?: return
    val ui = ReseamPatches.bundle().ui(activity)
    val due = Calendar.getInstance().apply { add(Calendar.HOUR_OF_DAY, 1) }
    val field = ui.textField(MessengerStrings.scheduledMessage).multiline(4)
    val day = ui.button(dayLabel(activity, due), null)
    val time = ui.button(timeLabel(activity, due), null)
    day.setOnClickListener {
        DatePickerDialog(activity, { _, year, month, date ->
            due.set(year, month, date)
            day.text = dayLabel(activity, due)
        }, due.get(Calendar.YEAR), due.get(Calendar.MONTH), due.get(Calendar.DAY_OF_MONTH)).show()
    }
    time.setOnClickListener {
        TimePickerDialog(activity, { _, hour, minute ->
            due.set(Calendar.HOUR_OF_DAY, hour)
            due.set(Calendar.MINUTE, minute)
            time.text = timeLabel(activity, due)
        }, due.get(Calendar.HOUR_OF_DAY), due.get(Calendar.MINUTE), DateFormat.is24HourFormat(activity)).show()
    }
    val body = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        addView(field)
        addView(ui.buttonRow(listOf(day, time)))
    }
    ui.dialog()
        .title(MessengerStrings.scheduleMessage)
        .view(body)
        .dismissAction(MessengerStrings.cancel)
        .action(MessengerStrings.schedule) { schedule(activity, thread, chat, field.text.trim(), due.timeInMillis) }
        .show()
}

private fun schedule(context: Context, thread: String, chat: String, text: String, at: Long) {
    val problem = when {
        text.isEmpty() -> MessengerStrings.scheduledNoText
        at - System.currentTimeMillis() < MIN_DELAY -> MessengerStrings.scheduledTooSoon
        all().size >= MAX_WAITING -> MessengerStrings.scheduledFull
        else -> null
    }
    if (problem != null) return context.showToast(problem, Toast.LENGTH_SHORT)
    val scheduled = Scheduled((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), thread, chat, text, at)
    preferences().edit().putString(scheduled.id.toString(), JSONObject().put("thread", thread).put("chat", chat).put("text", text).put("at", at).toString()).apply()
    arm(scheduled)
    context.showToast(MessengerStrings.scheduledFor(DateUtils.formatDateTime(context, at, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME)), Toast.LENGTH_SHORT)
}

private fun arm(message: Scheduled) {
    val alarms = app.getSystemService(AlarmManager::class.java)
    val send = sendIntent(message)
    val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
    if (exact) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, message.at, send) else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, message.at, send)
}

private fun sendIntent(message: Scheduled): PendingIntent =
    PendingIntent.getBroadcast(
        app,
        message.id,
        Intent(app, ScheduledSends::class.java).setAction(SEND).putExtra(MESSAGE_ID, message.id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

/** Lists waiting and missed messages; a tap cancels or removes one. */
@Export
fun manageScheduled(activity: Activity) {
    val ui = ReseamPatches.bundle().ui(activity)
    val messages = if (attached) all() else emptyList()
    if (messages.isEmpty()) {
        ui.dialog().title(MessengerStrings.scheduledMessages).message(MessengerStrings.scheduledEmpty).dismissAction(MessengerStrings.close).show()
        return
    }
    val now = System.currentTimeMillis()
    val labels = messages.map {
        val whenText = DateUtils.formatDateTime(activity, it.at, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME)
        val state = if (it.at > now) MessengerStrings.scheduledSends(whenText) else MessengerStrings.scheduledDue(whenText)
        "${it.chat.ifEmpty { MessengerStrings.unnamedChat }}: ${it.text}\n$state"
    }.toTypedArray<CharSequence?>()
    ui.dialog().title(MessengerStrings.scheduledMessages).choices(labels, -1) { index ->
        val message = messages[index]
        app.getSystemService(AlarmManager::class.java).cancel(sendIntent(message))
        preferences().edit().remove(message.id.toString()).apply()
        activity.showToast(MessengerStrings.scheduledCanceled, Toast.LENGTH_SHORT)
    }.dismissAction(MessengerStrings.close).show()
}

private fun dayLabel(context: Context, due: Calendar) = DateUtils.formatDateTime(context, due.timeInMillis, DateUtils.FORMAT_SHOW_DATE)

private fun timeLabel(context: Context, due: Calendar) = DateUtils.formatDateTime(context, due.timeInMillis, DateUtils.FORMAT_SHOW_TIME)
