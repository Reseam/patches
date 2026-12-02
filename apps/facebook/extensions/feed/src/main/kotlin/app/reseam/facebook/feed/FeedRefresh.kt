// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("FeedRefresh")

package app.reseam.facebook.feed

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.SystemClock
import app.reseam.facebook.settings.FeedSettings
import app.reseam.runtime.Export

private const val SHORT_ABSENCE_MS = 10 * 60 * 1000L

private var startedActivities = 0
private var leftAt = 0L

@Export
fun init(application: Application) {
    application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
        override fun onActivityStarted(activity: Activity) {
            startedActivities++
        }

        override fun onActivityStopped(activity: Activity) {
            if (--startedActivities == 0) leftAt = SystemClock.elapsedRealtime()
        }

        override fun onActivityCreated(activity: Activity, state: Bundle?) {}
        override fun onActivityResumed(activity: Activity) {}
        override fun onActivityPaused(activity: Activity) {}
        override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}
        override fun onActivityDestroyed(activity: Activity) {}
    })
}

@Export
fun keepsPlace(): Boolean = when (FeedSettings.keepPlace.value) {
    "always" -> true
    "short" -> SystemClock.elapsedRealtime() - leftAt < SHORT_ABSENCE_MS
    else -> false
}

// While away, the feed stays loaded so the return can keep its place.
@Export
fun keepsFeed(): Boolean = FeedSettings.keepPlace.value != "off"

@Export
fun backLeavesHome(): Boolean = FeedSettings.backLeavesHome.value
