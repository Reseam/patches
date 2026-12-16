// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.gmscore

import app.reseam.gmscore.signin.bindings.GoogleIdActivity
import app.reseam.gmscore.signin.bindings.GoogleIdSignIn
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

private const val LIBRARY = "androidx.credentials.playservices"
private const val PLAY_SERVICES_PROVIDER = "$LIBRARY.CredentialProviderPlayServicesImpl"
private const val PROVIDER_COMPANION = "$PLAY_SERVICES_PROVIDER\$Companion"
private const val IDENTITY_AUTH = "$LIBRARY.controllers.identityauth"
private const val BUTTON_CONTROLLER = "$IDENTITY_AUTH.getsigninintent.CredentialProviderGetSignInIntentController"
private const val HIDDEN_ACTIVITY = "$IDENTITY_AUTH.HiddenActivity"

private const val INTENT = "Landroid/content/Intent;"
private const val RESULT_RECEIVER = "Landroid/os/ResultReceiver;"

/**
 * Answers the Google button of an app with androidx.credentials 1.6 through Reseam Keyring. The app keeps its package
 * name, which Play services refuse once it is signed with another key. Saved passwords and passkeys keep their provider.
 */
fun PatchRuntime.keyringSignIn() {
    keyringSetup(manifest.packageName!!)
    addRequestActivity(GoogleIdActivity)

    val request = isGoogleButton.parameterTypes.single()
    for (provider in listOf(platformCredentialProvider.owner, PLAY_SERVICES_PROVIDER)) {
        klass(provider).method("onGetCredential") { param(1, request) }.before {
            val companion = staticField(klass(PLAY_SERVICES_PROVIDER).field("Companion"))
            whenTrue(companion.call(isGoogleButton, param(1))) {
                newInstance(BUTTON_CONTROLLER, "(${Type.Context})V", param(0))
                    .call(openButton, param(1), param(4), param(3), param(2))
                returnVoid()
            }
        }
    }

    // The library asks Play services for an intent here, and HiddenActivity only sends it.
    openButton.point { invokeVirtual { name("convertRequestToPlayServices") } }
        .next { resultOf() }
        .captureAs("request", "Landroid/os/Parcelable;")
        .after {
            val context = thisObject.fieldOfType(Type.Context)
            val intent = GoogleIdSignIn.googleButtonIntent(context, string(HIDDEN_ACTIVITY), capture("request"))
            thisObject.callVirtual(
                BUTTON_CONTROLLER, "generateHiddenActivityIntent", "($RESULT_RECEIVER$INTENT${Type.String})V",
                thisObject.field(controller.field("resultReceiver")), intent, string("SIGN_IN_INTENT"),
            )
            context.callVirtual(Type.Context, "startActivity", "($INTENT)V", intent)
            returnVoid()
        }
    hiddenActivityDispatch(HIDDEN_ACTIVITY).before {
        whenTrue(GoogleIdSignIn.startKeyring(thisObject, param(0))) { returnVoid() }
    }
}

private val isGoogleButton = klass(PROVIDER_COMPANION).method("isGetSignInIntentRequest\$credentials_play_services_auth")

private val controller = klass(BUTTON_CONTROLLER)
private val openButton = controller.method("invokePlayServices") { calls { name("convertRequestToPlayServices") } }
