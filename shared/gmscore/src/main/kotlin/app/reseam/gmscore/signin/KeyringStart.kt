// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import app.reseam.bundle.mainThreadHandler

private const val START_TIMEOUT_MILLIS = 3_000L

private var checked = false

/**
 * Binds Reseam Keyring, which starts it, and runs [onStarted] once it answers. Phones such as Xiaomi's keep
 * an app from being started by others until the user allows it.
 */
internal class KeyringStart(context: Context, private val onStarted: () -> Unit) : ServiceConnection {
    private val app = context.applicationContext
    private var bound = true

    init {
        app.bindService(keyringService(), this, Context.BIND_AUTO_CREATE)
    }

    fun stop() {
        if (bound) app.unbindService(this)
        bound = false
    }

    override fun onServiceConnected(name: ComponentName, service: IBinder) {
        if (bound) onStarted()
        stop()
    }

    override fun onServiceDisconnected(name: ComponentName) = Unit
}

internal fun Context.startKeyring(onStarted: () -> Unit, onBlocked: () -> Unit) {
    val handler = mainThreadHandler()
    val start = KeyringStart(this) {
        handler.removeCallbacksAndMessages(null)
        onStarted()
    }
    handler.postDelayed({
        start.stop()
        onBlocked()
    }, START_TIMEOUT_MILLIS)
}

/** Asks once a run, as a signed-in app loads nothing while Reseam Keyring can't start. */
internal fun askToAllowKeyring(activity: Activity) {
    if (checked || GoogleAccounts(activity).signedIn().isEmpty()) return
    checked = true
    activity.startKeyring(onStarted = {}) {
        if (!activity.isDestroyed) activity.startActivity(Intent(activity, KeyringBlockedActivity::class.java))
    }
}
