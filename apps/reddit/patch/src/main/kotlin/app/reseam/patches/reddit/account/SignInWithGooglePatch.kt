// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.account

import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patches.gmscore.keyringSignIn
import app.reseam.patches.reddit.RedditPatchStrings
import app.reseam.patches.reddit.core.REDDIT
import app.reseam.patches.reddit.core.redditSettings

val signInWithGoogle = patch(RedditPatchStrings.signInWithGoogle) {
    description(RedditPatchStrings.signInWithGoogleDescription)
    compatibleWith(REDDIT)
    dependsOn(redditSettings)

    execute {
        keyringSignIn()
        // Reddit is moving its Google button to androidx.credentials. The older sign-in client only reaches Play services.
        usesCredentialManager.alwaysReturn(true)
        // A login prepared before the tap goes straight to Play services. Without one, Reddit makes the request at the tap.
        authWithGoogle.before { param(1).assign(nullObject) }
    }
}

private val credentialManagerFlag = method("authFeatures") { strings("android_google_sign_in_v2") }
    .point { string("android_google_sign_in_v2") }
    .next { opcode(Opcode.IPUT_OBJECT) }
    .field("credentialManagerFlag")
private val usesCredentialManager = method("usesCredentialManager") {
    params()
    returns(Type.Boolean)
    accesses { owner(credentialManagerFlag.owner); name(credentialManagerFlag.name) }
}

private val authWithGoogle = method("authWithGoogle") {
    calls(klass("com.reddit.auth.login.impl.credentialsmanager.RedditCredentialsDataSource\$authWithGoogle\$3").method("<init>"))
    param(0, "Landroid/app/Activity;")
}
