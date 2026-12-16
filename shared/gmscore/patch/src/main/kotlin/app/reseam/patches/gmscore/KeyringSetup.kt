// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.gmscore

import app.reseam.gmscore.signin.bindings.SignInInstallReceiver
import app.reseam.gmscore.signin.bindings.SignInSetup
import app.reseam.gmscore.signin.bindings.KeyringBlockedActivity
import app.reseam.gmscore.signin.bindings.SignInSetupActivity
import app.reseam.patch.PatchRuntime

private const val KEYRING_PACKAGE = "app.reseam.keyring"
private const val MANAGER_PACKAGE = "app.reseam.manager"

/** Ships Reseam Keyring, the app that holds the Google accounts, and installs it when the app first adds one. */
internal fun PatchRuntime.keyringSetup() {
    files.copy("resources/keyring.apk", "assets/reseam-patches/keyring.apk")
    bytecode.redirectCalls("android.accounts.AccountManager", "addAccount", SignInSetup.addAccount)
    manifest.addPermission("android.permission.REQUEST_INSTALL_PACKAGES")
    manifest.edit {
        queryPackage(KEYRING_PACKAGE)
        queryPackage(MANAGER_PACKAGE)
        component("receiver", SignInInstallReceiver)
    }
    addRequestActivity(SignInSetupActivity)
    addRequestActivity(KeyringBlockedActivity)
}
