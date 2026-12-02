// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.notifications

import app.reseam.messenger.notifications.bindings.Notifications
import app.reseam.messenger.notifications.bindings.QuietMode
import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.skipWhen
import app.reseam.patches.messenger.core.MESSENGER

// Silences the ringtone and vibration of incoming calls for Quiet mode and Quiet incoming calls alike.
val callAlerts = patch {
    compatibleWith(MESSENGER)

    execute {
        appEntry { Notifications.init(application) }
        listOf(ringtoneStart, vibrationStart).forEach { it.skipWhen { QuietMode.silentCall() } }
    }
}

private val callAlert = method("callAlert") { strings("Maybe start ringing", "Maybe start vibrate") }

private val ringtoneStart = callAlert.point { string("Maybe start ringing") }
    .next { invokeVirtual { params(Type.String, Type.String, Type.Boolean); returns(Type.Void) } }

private val vibrationStart = callAlert.point { string("Maybe start vibrate") }
    .next { invokeStatic { params("android.os.Vibrator", "androidx.media.AudioAttributesCompat", "[J") } }
