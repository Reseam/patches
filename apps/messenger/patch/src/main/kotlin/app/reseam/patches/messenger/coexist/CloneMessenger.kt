// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.coexist

import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.signatureCheck
import app.reseam.patches.meta.CloneStrings
import app.reseam.patches.meta.cloneFor

val cloneMessenger = cloneFor(
    MESSENGER,
    "com.facebook.",
    CloneStrings(
        MessengerPatchStrings.cloneMessenger,
        MessengerPatchStrings.cloneMessengerDescription,
        MessengerPatchStrings.cloneMessengerPackageName,
        MessengerPatchStrings.cloneMessengerPackageNameDescription,
        MessengerPatchStrings.cloneMessengerAppName,
        MessengerPatchStrings.cloneMessengerAppNameDescription,
    ),
    defaultPackage = "com.facebook.orca.clone",
    defaultName = "Messenger Clone",
) {
    dependsOn(signatureCheck)
    enabledByDefault(false)
}
