// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.coexist

import app.reseam.patch.patch
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MESSENGER_PACKAGE

val installBesideMetaApps = patch(MessengerPatchStrings.installBesideMetaApps) {
    description(MessengerPatchStrings.installBesideMetaAppsDescription)
    compatibleWith(MESSENGER)

    execute {
        // Meta's apps declare the same family permissions; Android refuses a second declaration from another signer.
        // Messenger keeps using them, and its own calls never need them.
        manifest.edit {
            findByTag("permission")
                .filterNot { it["android:name"].orEmpty().startsWith("$MESSENGER_PACKAGE.") }
                .forEach { it.remove() }
        }
    }
}
