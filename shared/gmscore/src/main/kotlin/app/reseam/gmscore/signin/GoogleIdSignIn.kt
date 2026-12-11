// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("GoogleIdSignIn")

package app.reseam.gmscore.signin

import android.accounts.Account
import android.accounts.AccountManager
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Parcelable
import app.reseam.gmscore.usesGmsCore
import app.reseam.runtime.Export
import java.io.IOException
import kotlin.concurrent.thread

private const val TYPE = "TYPE"
private const val REQUEST = "REQUEST_TYPE"
private const val REQUEST_CODE = "ACTIVITY_REQUEST_CODE"
private const val BEGIN_SIGN_IN = "BEGIN_SIGN_IN"
private const val SIGN_IN_INTENT = "SIGN_IN_INTENT"
private const val SIGN_IN = 1
// Play services' CommonStatusCodes.
private const val SUCCESS = 0
private const val CANCELED = 16

/**
 * Answers androidx.credentials' Google sign-in from the app's own accounts while Play services
 * serve the app: they refuse its sign-in client under the new package name. [hidden] is the
 * library's HiddenActivity, which hands the result back to the app as it would Play services'. A
 * recreated [hidden] is already waiting for the result.
 */
@Export
fun start(hidden: Activity, state: Bundle?): Boolean {
    val type = hidden.intent.getStringExtra(TYPE)
    if (usesGmsCore() || (type != BEGIN_SIGN_IN && type != SIGN_IN_INTENT)) return false
    if (state != null) return true
    @Suppress("DEPRECATION")
    val request = hidden.intent.getParcelableExtra<Parcelable>(REQUEST) ?: return false
    hidden.startActivityForResult(
        Intent(hidden, GoogleIdActivity::class.java).putExtra(TYPE, type).putExtra(REQUEST, request),
        hidden.intent.getIntExtra(REQUEST_CODE, 1),
    )
    return true
}

private class IdTokenRequest(val serverClientId: String, val nonce: String?, val authorizedOnly: Boolean)

@Export
class GoogleIdActivity : Activity() {
    private lateinit var request: IdTokenRequest
    private val accounts by lazy { GoogleAccounts(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        request = idTokenRequest(intent.getStringExtra(TYPE), intent.getParcelableExtra(REQUEST)!!)
            ?: return finishWith(CANCELED)
        // A sign back in offers only accounts that used the app before, which this app does not record.
        if (request.authorizedOnly) return finishWith(CANCELED)
        choose()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val name = data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
        if (requestCode == SIGN_IN && resultCode == RESULT_OK && name != null) {
            signIn(accounts.list().first { it.name == name })
        } else {
            val available = available()
            if (available.isEmpty()) finishWith(CANCELED) else offer(available)
        }
    }

    // With no account in this app or any other there is nothing to choose, so the sign-in page opens directly.
    private fun choose() {
        val available = available()
        if (available.isEmpty()) addAccount() else offer(available)
    }

    private fun offer(available: List<Account>) = chooseAccount(available, ::signIn, ::addAccount) { finishWith(CANCELED) }

    private fun available() = accounts.list().asList() + accounts.shared()

    private fun addAccount() =
        startActivityForResult(Intent(this, SignInActivity::class.java).putExtra(NEW_ACCOUNT, true), SIGN_IN)

    private fun signIn(account: Account) = thread {
        try {
            val own = accounts.adopt(account)
            val token = accounts.idToken(own, request.serverClientId, request.nonce)
            runOnUiThread { finishWith(SUCCESS, safeParcel { string(1, own.name); string(7, token) }) }
        } catch (exception: IOException) {
            showSignInFailure(exception)
            runOnUiThread { finishWith(CANCELED) }
        }
    }

    private fun finishWith(status: Int, credential: ByteArray? = null) {
        val data = Intent().putExtra("status", safeParcel { int(1000, 1); int(1, status) })
        credential?.let { data.putExtra("sign_in_credential", it) }
        setResult(if (status == SUCCESS) RESULT_OK else RESULT_CANCELED, data)
        finish()
    }
}

// BeginSignInRequest keeps the options in field 2; GetSignInIntentRequest is flat.
private fun idTokenRequest(type: String?, request: Parcelable): IdTokenRequest? =
    SafeParcelFields.read(request) {
        if (type == BEGIN_SIGN_IN) {
            nested(2)?.run { string(2)?.let { IdTokenRequest(it, string(3), bool(4)) } }
        } else {
            string(1)?.let { IdTokenRequest(it, string(4), false) }
        }
    }
