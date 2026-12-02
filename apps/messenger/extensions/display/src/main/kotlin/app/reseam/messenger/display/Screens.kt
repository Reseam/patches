// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Screens")

package app.reseam.messenger.display

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import app.reseam.bundle.findActivity
import app.reseam.messenger.settings.DisplaySettings
import app.reseam.runtime.Export
import kotlin.math.abs

private var started = false

@Export
fun initScreens(application: Application) {
    if (started) return
    started = true
    application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
        override fun onActivityResumed(activity: Activity) {
            DisplaySettings.refreshRate.value.toFloatOrNull()?.let { refreshRate(activity, it) }
        }

        override fun onActivityCreated(activity: Activity, state: Bundle?) {}
        override fun onActivityStarted(activity: Activity) {}
        override fun onActivityPaused(activity: Activity) {}
        override fun onActivityStopped(activity: Activity) {}
        override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}
        override fun onActivityDestroyed(activity: Activity) {}
    })
}

/** Keeps an open chat out of screenshots, screen recordings and the app switcher's preview. */
@Export
fun secureChat(context: Context?, secure: Boolean) {
    val window = context?.findActivity()?.window ?: return
    if (secure) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
}

private fun refreshRate(activity: Activity, hz: Float) {
    val window = activity.window ?: return
    val display = activity.display ?: return
    val current = display.mode
    val mode = display.supportedModes
        .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
        .minByOrNull { abs(it.refreshRate - hz) } ?: return
    window.attributes = window.attributes.apply { preferredDisplayModeId = mode.modeId }
}
