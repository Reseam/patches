// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.core

import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method

/** Every chat opens through this launcher, with the chat in its ThreadViewParams argument; it answers whether it handled it. */
val chatLaunch = method("chatLaunch") {
    strings("messaging.navigation.threadviewlauncher.ThreadViewLauncherSpec")
    hasParam("com.facebook.messaging.threadview.params.ThreadViewParams")
}

val launchedThread = klass("com.facebook.messaging.threadview.params.ThreadViewParams").fieldOfType(THREAD_KEY)

val chatFragment = klass("chatFragment") { strings("is_thread_open_state") }

val composeFragment = klass("composeFragment") { strings("composerActionButtons") }

private val sendTextMessage = method("sendTextMessage") { strings("ComposeFragment.sendTextMessage") }

/** Every Send and Enter starts here, before the composer's text is read; it is the screen's one caller of the text send. */
val composeSend = method("composeSend") {
    inClass(klass(sendTextMessage.owner))
    params(sendTextMessage.owner)
    calls(sendTextMessage)
}
