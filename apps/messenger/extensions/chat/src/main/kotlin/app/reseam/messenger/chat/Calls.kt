// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Calls")

package app.reseam.messenger.chat

import android.view.View
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.findActivity
import app.reseam.messenger.settings.ConversationSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.runtime.Export

private var confirmed = false

/** Taps the call button again, as the user did, once they confirmed. */
@Export
external fun placeCall(listener: Any?, button: View?, action: String?, flags: Int)

/** Asks before a call button starts a call; Call places it, Cancel doesn't. */
@Export
fun asksFirst(listener: Any?, button: View?, action: String?, flags: Int): Boolean {
    if (confirmed) {
        confirmed = false
        return false
    }
    if (!ConversationSettings.confirmCalls.value) return false
    val activity = button?.context?.findActivity() ?: return false
    ReseamPatches.bundle().ui(activity).dialog()
        .title(MessengerStrings.confirmCallTitle)
        .dismissAction(MessengerStrings.cancel)
        .action(MessengerStrings.call) {
            confirmed = true
            placeCall(listener, button, action, flags)
        }
        .show()
    return true
}
