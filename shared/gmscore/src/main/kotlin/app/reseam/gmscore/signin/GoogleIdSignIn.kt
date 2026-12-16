// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("GoogleIdSignIn")

package app.reseam.gmscore.signin

import android.accounts.Account
import android.accounts.AccountManager
import android.accounts.AccountManagerFuture
import android.accounts.AccountsException
import android.accounts.OperationCanceledException
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Parcelable
import app.reseam.bundle.Logger
import app.reseam.bundle.showToast
import app.reseam.gmscore.settings.GmsCoreStrings
import app.reseam.gmscore.usesGmsCore
import app.reseam.runtime.Export
import java.io.IOException
import kotlin.concurrent.thread

private const val TYPE = "TYPE"
private const val REQUEST = "REQUEST_TYPE"
private const val REQUEST_CODE = "ACTIVITY_REQUEST_CODE"
private const val BEGIN_SIGN_IN = "BEGIN_SIGN_IN"
private const val SIGN_IN_INTENT = "SIGN_IN_INTENT"
// Play services' CommonStatusCodes.
private const val SUCCESS = 0
private const val CANCELED = 16

/**
 * Answers androidx.credentials' Google sign-in through Reseam Keyring while Play services
 * serve the app: they refuse its sign-in client under the new package name. [hidden] is the
 * library's HiddenActivity, which hands the result back to the app as it would Play services'. A
 * recreated [hidden] is already waiting for the result.
 */
@Export
fun start(hidden: Activity, state: Bundle?): Boolean = !usesGmsCore() && startKeyring(hidden, state)

/** As [start], for an app that keeps its package name and signs in only through Reseam Keyring. */
@Export
fun startKeyring(hidden: Activity, state: Bundle?): Boolean {
    val type = hidden.intent.getStringExtra(TYPE)
    if (type != BEGIN_SIGN_IN && type != SIGN_IN_INTENT) return false
    if (state != null) return true
    @Suppress("DEPRECATION")
    val request = hidden.intent.getParcelableExtra<Parcelable>(REQUEST) ?: return false
    hidden.startActivityForResult(
        Intent(hidden, GoogleIdActivity::class.java).putExtra(TYPE, type).putExtra(REQUEST, request),
        hidden.intent.getIntExtra(REQUEST_CODE, 1),
    )
    return true
}

/** Opens [hiddenActivity], the library's HiddenActivity, with the [request] of a Google button, as versions before 1.6 do. */
@Export
fun googleButtonIntent(context: Context, hiddenActivity: String, request: Parcelable): Intent =
    Intent().setClassName(context, hiddenActivity).putExtra(REQUEST, request)

private class IdTokenRequest(val serverClientId: String, val nonce: String?, val authorizedOnly: Boolean)

@Export
class GoogleIdActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        val request = idTokenRequest(intent.getStringExtra(TYPE), intent.getParcelableExtra(REQUEST)!!)
        // A sign back in offers only accounts that used the app before, which this app does not record.
        if (request == null || request.authorizedOnly || savedInstanceState != null) return finishWith(CANCELED)
        addAccount(AccountManager.get(this), ACCOUNT_TYPE, null, null, null, this, { signIn(request, it) }, null)
    }

    private fun signIn(request: IdTokenRequest, added: AccountManagerFuture<Bundle>) = thread {
        try {
            val account = Account(added.result.getString(AccountManager.KEY_ACCOUNT_NAME)!!, ACCOUNT_TYPE)
            val token = GoogleAccounts(this).idToken(account, request.serverClientId, request.nonce)
            runOnUiThread { finishWith(SUCCESS, safeParcel { string(1, account.name); string(7, token) }) }
        } catch (_: OperationCanceledException) {
            runOnUiThread { finishWith(CANCELED) }
        } catch (exception: AccountsException) {
            fail(exception)
        } catch (exception: IOException) {
            fail(exception)
        }
    }

    private fun fail(exception: Exception) {
        Logger.error(exception) { "Google sign-in failed" }
        showToast(GmsCoreStrings.googleSignInFailed)
        runOnUiThread { finishWith(CANCELED) }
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
