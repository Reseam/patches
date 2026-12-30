// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("AppLock")

package app.reseam.discord.lock

import android.app.Activity
import android.app.Application
import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.text.format.DateUtils
import android.view.WindowManager
import app.reseam.discord.settings.DiscordSettings
import app.reseam.runtime.Export
import java.util.WeakHashMap

// Calls are answered on a screen of their own, which stays open to whoever picks up the phone.
private val CHAT_SCREENS = setOf(
    "com.discord.main.MainActivity",
    "com.discord.nativeapp.MainActivity",
    "com.discord.share.ShareActivity",
    "com.discord.nativeapp.ShareActivity",
)

@Export
fun start(application: Application) = application.registerActivityLifecycleCallbacks(AppLockCallbacks(application))

@Export
fun canLock(context: Context): Boolean = context.getSystemService(KeyguardManager::class.java).isDeviceSecure

private class AppLockCallbacks(private val application: Application) : Application.ActivityLifecycleCallbacks {
    private val lockScreens = WeakHashMap<Activity, LockScreen>()
    private var locked = true
    private var visibleActivities = 0
    private var leftAt: Long? = null

    private val enabled get() = DiscordSettings.appLock.value && canLock(application)
    private val delay get() = DiscordSettings.appLockDelay.value.toLong() * DateUtils.SECOND_IN_MILLIS
    private val Activity.showsChats get() = javaClass.name in CHAT_SCREENS

    override fun onActivityStarted(activity: Activity) {
        visibleActivities++
        leftAt?.let { if (SystemClock.elapsedRealtime() - it >= delay) locked = true }
        leftAt = null
        if (locked && enabled && activity.showsChats) lockScreens.getOrPut(activity) { LockScreen(activity, ::unlock) }
    }

    override fun onActivityStopped(activity: Activity) {
        visibleActivities--
        if (visibleActivities == 0 && !activity.isChangingConfigurations) leftAt = SystemClock.elapsedRealtime()
        if (lockScreens[activity]?.isAsking == false) close(activity)
    }

    override fun onActivityResumed(activity: Activity) {
        if (activity.showsChats) activity.hideInRecents(false)
    }

    override fun onActivityPaused(activity: Activity) {
        if (activity.showsChats) activity.hideInRecents(enabled)
    }

    override fun onActivityDestroyed(activity: Activity) = close(activity)

    override fun onActivityCreated(activity: Activity, state: Bundle?) {}

    override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}

    private fun close(activity: Activity) {
        lockScreens.remove(activity)?.close()
    }

    private fun unlock() {
        locked = false
        lockScreens.keys.toList().forEach(::close)
    }
}

// Before Android 13 the flag that does this blocks screenshots too, so it is only set while the activity is paused.
private fun Activity.hideInRecents(hide: Boolean) = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> setRecentsScreenshotEnabled(!hide)
    hide -> window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    else -> window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
}
