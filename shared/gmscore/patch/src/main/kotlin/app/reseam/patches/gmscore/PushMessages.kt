// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.gmscore

import app.reseam.gmscore.bindings.GmsCorePushReceiver
import app.reseam.patch.PatchRuntime
import app.reseam.patches.bundle.action

private const val RECEIVE = "com.google.android.c2dm.intent.RECEIVE"
private const val SENDER_PERMISSION = "com.google.android.c2dm.permission.SEND"

/**
 * Takes push messages from Play services as well as GmsCore. A receiver can only trust one sender, so
 * the app's own keeps Play services and a second one takes GmsCore's.
 */
internal fun PatchRuntime.receivePushMessages(names: GmsCoreNames) = manifest.edit {
    val gmsCorePermission = names.rename(SENDER_PERMISSION)!!
    val receivers = findByTag("receiver").filter { it["android:permission"] == gmsCorePermission }
    if (receivers.isEmpty()) return@edit
    receivers.forEach { it["android:permission"] = SENDER_PERMISSION }
    component("receiver", GmsCorePushReceiver, exported = true) {
        this["android:permission"] = gmsCorePermission
        appendChild(createElement("intent-filter").apply { appendChild(action(RECEIVE)) })
    }
}
