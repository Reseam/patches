// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.gmscore

import app.reseam.gmscore.bindings.PlayServicesProvider
import app.reseam.gmscore.signin.bindings.AccountsProvider
import app.reseam.gmscore.signin.bindings.AuthenticatorService
import app.reseam.gmscore.signin.bindings.GoogleSignIn
import app.reseam.gmscore.signin.bindings.SignInActivity
import app.reseam.gmscore.signin.bindings.TokenService
import app.reseam.patch.ExtMethod
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.className
import app.reseam.patch.dex.Opcode
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

private const val AUTHENTICATOR_XML = "reseam_google_authenticator"
private const val AUTHENTICATOR = "android.accounts.AccountAuthenticator"
private const val PLAY_SERVICES = "com.google.android.gms"
private const val TOKEN_SERVICE = "com.google.android.gms.auth.GetToken"
private const val TOKEN_DATA = "com.google.android.gms.auth.TokenData"

/**
 * Lets the app sign in through the installed Google Play services as well as GmsCore, picked each
 * time it starts. Google-only parts of Play services, the accounts and tokens, then run inside the
 * app. [servedNames] and [servedUris] are the Play services constants the app reads, and
 * [permissions] the Play services permissions it uses.
 */
internal fun PatchRuntime.playServicesSignIn(
    servedNames: Collection<String>,
    servedUris: Collection<String>,
    permissions: Collection<String>,
    newPackage: String,
    signature: String,
) {
    val accountType = "$newPackage.google"
    val accountsAuthority = "$newPackage.auth.accounts"

    appEntry { PlayServicesProvider.init(application) }
    val routed = loadsThrough(servedNames, PlayServicesProvider.name) + loadsThrough(servedUris, PlayServicesProvider.uri)
    log.info("Routed $routed Play services constants through the app's provider choice")
    // The token service is the one the app serves itself; name routing leaves non-Google names alone.
    tokenServiceComponents.forEach {
        point { string(PLAY_SERVICES) }.captureAs("package", Type.String)
            .after { capture("package").assign(PlayServicesProvider.tokenServicePackage()) }
        point { string(TOKEN_SERVICE) }.captureAs("class", Type.String)
            .after { capture("class").assign(PlayServicesProvider.tokenServiceClass()) }
    }

    // Play services refuses the renamed app the services it keeps for Google's own apps, and its
    // client rethrows that refusal on the thread that connected, which crashes the app. The refusal
    // now fails the connection the way any other broker error does.
    serviceBrokerCalls.forEach {
        val failure = point {
            string("IGmsServiceBroker.getService failed")
            then { invokeStatic { owner("android.util.Log") } }
            then { field { type("Ljava/util/concurrent/atomic/AtomicInteger;") } }
        }
        point {
            opcode(Opcode.MOVE_EXCEPTION)
            then { opcode(Opcode.THROW) }
        }.before { jumpTo(failure) }
    }

    GoogleSignIn.accountType.implement { returnValue(string(accountType)) }
    GoogleSignIn.accountsAuthority.implement { returnValue(string(accountsAuthority)) }
    GoogleSignIn.appSignature.implement { returnValue(string(signature)) }
    GoogleSignIn.tokenData.implement {
        returnValue(
            newInstance(
                TOKEN_DATA,
                "(ILjava/lang/String;Ljava/lang/Long;ZZLjava/util/List;Ljava/lang/String;)V",
                int(1), param(0), param(1), bool(false), bool(false), param(2), string(""),
            ),
        )
    }

    // The manifest cannot change with the choice, so the app asks for Google's permissions beside GmsCore's.
    permissions.forEach(manifest::addPermission)
    manifest.edit {
        queryPackage(PLAY_SERVICES)
        // From Android 11 the app cannot see the other patched apps it copies shared accounts from.
        queryIntent(AUTHENTICATOR)
        val application = application()
        resources.addFile(
            "xml",
            AUTHENTICATOR_XML,
            "res/xml/$AUTHENTICATOR_XML.xml",
            authenticatorXml(accountType, application["android:icon"], application["android:label"]).toByteArray(),
        )
        component("provider", AccountsProvider) { this["android:authorities"] = accountsAuthority }
        component("service", TokenService)
        // Android binds the authenticator from the system process, so it has to be exported.
        component("service", AuthenticatorService, exported = true) {
            appendChild(createElement("intent-filter").apply { appendChild(action(AUTHENTICATOR)) })
            appendChild(createElement("meta-data").apply {
                this["android:name"] = AUTHENTICATOR
                this["android:resource"] = "@xml/$AUTHENTICATOR_XML"
            })
        }
    }
    manifest.addActivity(className(SignInActivity.descriptor)) {
        this["android:theme"] = "@android:style/Theme.DeviceDefault.Light.NoActionBar"
        this["android:configChanges"] = "orientation|screenSize|screenLayout|keyboardHidden"
    }
}

private fun PatchRuntime.loadsThrough(values: Collection<String>, function: ExtMethod): Int =
    values.sumOf { value ->
        val loads = methods("loads of $value") { strings(value) }.points { string(value) }.all
        loads.forEach { load -> load.captureAs("value", Type.String).after { capture("value").assign(function(capture("value"))) } }
        loads.size
    }

private fun authenticatorXml(accountType: String, icon: String?, label: String?) = """
    <account-authenticator xmlns:android="http://schemas.android.com/apk/res/android"
        android:accountType="$accountType"
        ${icon?.let { "android:icon=\"$it\" android:smallIcon=\"$it\"" }.orEmpty()}
        ${label?.let { "android:label=\"$it\"" }.orEmpty()} />
""".trimIndent()

// GoogleAuthUtil's static initializer, which names Play services' token service. Apps that never
// ask it for tokens leave it out.
private val tokenServiceComponents = methods("tokenServiceComponent") { strings(TOKEN_SERVICE) }

// Play services' BaseGmsClient connecting through the service broker, where its error strings survive.
private val serviceBrokerCalls = methods("serviceBrokerCall") {
    strings("IGmsServiceBroker.getService failed", "mServiceBroker is null, client disconnected")
}
