// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.gms

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patches.gmscore.gmsCoreSupportFor
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MESSENGER_PACKAGE
import app.reseam.patches.messenger.core.MESSENGER_SIGNATURE
import app.reseam.patches.messenger.core.messengerSettings

private val mainActivityCreated = method("mainActivityCreated") { strings("MainActivity_onCreate_end") }

val gmsCoreSupport = gmsCoreSupportFor(
    MESSENGER,
    messengerSettings,
    signature = MESSENGER_SIGNATURE,
    defaultPackageName = "app.reseam.android.messenger",
    mainActivityCreated,
    enabledByDefault = false,
) {
    // Restoring encrypted backups looks the app up in a list of Meta's own packages, and crashes when it is not there.
    backupPackageName.after { capture("packageName").assign(string(MESSENGER_PACKAGE)) }
}

private val backupPackageName = method("encryptedBackupPreferences") {
    strings("autobackupprefs", "fbautobackupprefs")
    name("<init>")
}
    .point("packageName") { invokeVirtual { owner(Type.Context); name("getPackageName") } }
    .next { resultOf(Type.String) }
    .captureAs("packageName", Type.String)
