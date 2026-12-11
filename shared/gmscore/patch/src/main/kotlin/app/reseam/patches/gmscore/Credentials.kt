// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.gmscore

import app.reseam.gmscore.signin.bindings.GoogleIdActivity
import app.reseam.gmscore.signin.bindings.GoogleIdSignIn
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.className
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

/**
 * Sends androidx.credentials' Google sign-in to whoever serves the app's Play services. On Android
 * 14+ the library prefers the system Credential Manager, which reaches only Google Play services,
 * and those refuse the renamed app; the library's Play services path reaches GmsCore, or without
 * it the app's own accounts.
 */
fun PatchRuntime.credentialManagerSignIn() {
    platformCredentialProvider.alwaysReturn(false)
    hiddenActivityDispatch.before { whenTrue(GoogleIdSignIn.start(thisObject, param(0))) { returnVoid() } }
    manifest.addActivity(className(GoogleIdActivity.descriptor)) {
        this["android:theme"] = "@android:style/Theme.Translucent.NoTitleBar"
    }
}

private val platformCredentialProvider = method("platformCredentialProvider") {
    name("isAvailableOnDevice")
    params()
    returns(Type.Boolean)
    accesses { type("android.credentials.CredentialManager") }
}

private const val HIDDEN_ACTIVITY = "androidx.credentials.playservices.HiddenActivity"

// The waiting-for-result check in onCreate, after the result receiver and saved state are read and
// before the per-type handlers, which minified apps inline.
private val hiddenActivityDispatch = klass(HIDDEN_ACTIVITY)
    .method("onCreate")
    .point {
        opcode(Opcode.IGET_BOOLEAN)
        field { owner(HIDDEN_ACTIVITY) }
    }
