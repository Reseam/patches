// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.gmscore

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.method

/**
 * Sends androidx.credentials sign-in to GmsCore. On Android 14+ the library prefers the system
 * Credential Manager, which reaches only Google Play services, and those refuse the renamed app.
 */
fun PatchRuntime.signInThroughGmsCore() {
    platformCredentialProvider.alwaysReturn(false)
}

private val platformCredentialProvider = method("platformCredentialProvider") {
    name("isAvailableOnDevice")
    params()
    returns(Type.Boolean)
    accesses { type("android.credentials.CredentialManager") }
}
