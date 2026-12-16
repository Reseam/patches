// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedWindows")
@file:Suppress("DEPRECATION", "unused")

package app.reseam.universal.permissions

import android.Manifest.permission.SCHEDULE_EXACT_ALARM
import android.Manifest.permission.SYSTEM_ALERT_WINDOW
import android.Manifest.permission.USE_EXACT_ALARM
import android.app.AlarmManager
import android.app.PendingIntent
import android.view.View
import android.view.ViewGroup
import android.view.ViewManager
import android.view.WindowManager
import app.reseam.runtime.Export
import java.util.Collections
import java.util.WeakHashMap

private val OVERLAY_TYPES = setOf(
    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
    WindowManager.LayoutParams.TYPE_PHONE,
    WindowManager.LayoutParams.TYPE_PRIORITY_PHONE,
    WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
    WindowManager.LayoutParams.TYPE_SYSTEM_ERROR,
    WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY,
)

/** Overlay windows Android refused, which the app believes it shows. */
private val refusedWindows: MutableSet<View> = Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

@Export
fun addView(manager: ViewManager, view: View, params: ViewGroup.LayoutParams) {
    try {
        manager.addView(view, params)
    } catch (refused: RuntimeException) {
        val overlay = params is WindowManager.LayoutParams && params.type in OVERLAY_TYPES
        val denied = refused is WindowManager.BadTokenException || refused is SecurityException

        if (!overlay || !denied || !isSpoofed(SYSTEM_ALERT_WINDOW)) throw refused
        refusedWindows.add(view)
    }
}

@Export
fun updateViewLayout(manager: ViewManager, view: View, params: ViewGroup.LayoutParams) {
    if (view !in refusedWindows) manager.updateViewLayout(view, params)
}

@Export
fun removeView(manager: ViewManager, view: View) {
    if (!refusedWindows.remove(view)) manager.removeView(view)
}

@Export
fun removeViewImmediate(manager: WindowManager, view: View) {
    if (!refusedWindows.remove(view)) manager.removeViewImmediate(view)
}

private fun isExactAlarmSpoofed() = isSpoofed(SCHEDULE_EXACT_ALARM) || isSpoofed(USE_EXACT_ALARM)

@Export
fun canScheduleExactAlarms(manager: AlarmManager): Boolean = isExactAlarmSpoofed() || manager.canScheduleExactAlarms()

/** Runs [exact], or [inexact] when Android refuses an exact alarm the app was told it may set. */
private inline fun exactly(exact: () -> Unit, inexact: () -> Unit) {
    try {
        exact()
    } catch (refused: SecurityException) {
        if (!isExactAlarmSpoofed()) throw refused
        inexact()
    }
}

@Export
fun setExact(manager: AlarmManager, type: Int, triggerAtMillis: Long, operation: PendingIntent) =
    exactly({ manager.setExact(type, triggerAtMillis, operation) }) { manager.set(type, triggerAtMillis, operation) }

@Export
fun setExactAndAllowWhileIdle(manager: AlarmManager, type: Int, triggerAtMillis: Long, operation: PendingIntent) =
    exactly({ manager.setExactAndAllowWhileIdle(type, triggerAtMillis, operation) }) {
        manager.setAndAllowWhileIdle(type, triggerAtMillis, operation)
    }

@Export
fun setAlarmClock(manager: AlarmManager, info: AlarmManager.AlarmClockInfo, operation: PendingIntent) =
    exactly({ manager.setAlarmClock(info, operation) }) {
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, info.triggerTime, operation)
    }
