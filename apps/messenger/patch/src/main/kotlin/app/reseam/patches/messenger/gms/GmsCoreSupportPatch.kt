// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.gms

import app.reseam.patch.method
import app.reseam.patches.gmscore.gmsCoreSupportFor
import app.reseam.patches.messenger.core.MESSENGER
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
)
