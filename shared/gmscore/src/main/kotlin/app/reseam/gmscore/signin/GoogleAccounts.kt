// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.accounts.Account
import android.accounts.AccountManager
import android.content.Context
import android.os.Bundle
import app.reseam.gmscore.originalPackageName
import java.io.IOException

// The scope Play services answers with the account's ID instead of a token.
private const val ACCOUNT_ID_SCOPE = "^^_account_id_^^"
private const val ACCOUNT_ID = "accountId"
private const val KEY_ERROR = "Error"
// A token is refreshed this long before Google lets it expire, so a request never carries a dead one.
private const val EXPIRY_MARGIN_SECONDS = 300

fun signedInToken(context: Context, scope: String): String? =
    GoogleAccounts(context).run { list().firstOrNull()?.let { token(it, scope).value } }

internal class GoogleAccounts(context: Context) {
    private val manager = AccountManager.get(context)
    private val client by lazy { GoogleAuthClient(context) }

    fun list(): Array<Account> = manager.getAccountsByType(accountType())

    fun add(oauthToken: String): Account {
        val credentials = client.signIn(oauthToken)
        val account = Account(credentials.email, accountType())
        if (!manager.addAccountExplicitly(account, credentials.masterToken, null)) {
            manager.setPassword(account, credentials.masterToken)
        }
        return account
    }

    fun token(account: Account, scope: String): AppToken =
        cached(account, scope) ?: request(account, scope).also { token ->
            manager.setAuthToken(account, scope, token.value)
            manager.setUserData(account, expiryKey(scope), token.expiresAt?.toString())
            manager.setUserData(account, scopesKey(scope), token.scopes.joinToString(" "))
            token.accountId?.let { manager.setUserData(account, ACCOUNT_ID, it) }
        }

    fun idToken(account: Account, serverClientId: String, nonce: String?): String =
        request(account, "audience:server:client_id:$serverClientId", nonce?.let(::nonceOptions)).value

    fun invalidate(token: String) = manager.invalidateAuthToken(accountType(), token)

    fun accountsResult() = Bundle().apply { putParcelableArray("accounts", list()) }

    fun tokenResult(account: Account, scope: String): Bundle = Bundle().apply {
        putString(AccountManager.KEY_ACCOUNT_NAME, account.name)
        putString(AccountManager.KEY_ACCOUNT_TYPE, account.type)
        try {
            val token = if (scope == ACCOUNT_ID_SCOPE) AppToken(accountId(account), null, emptyList(), null) else token(account, scope)
            putString(AccountManager.KEY_AUTHTOKEN, token.value)
            putBundle("tokenDetails", Bundle().apply { putParcelable("TokenData", tokenData(token.value, token.expiresAt, token.scopes)) })
            putString(KEY_ERROR, "OK")
        } catch (exception: AuthException) {
            putString(KEY_ERROR, exception.error)
        } catch (_: IOException) {
            putString(KEY_ERROR, "NetworkError")
        }
    }

    private fun request(account: Account, scope: String, options: String? = null): AppToken {
        val masterToken = manager.getPassword(account) ?: throw AuthException("BadAuthentication")
        return client.appToken(account.name, masterToken, originalPackageName(), appSignature(), scope, options)
    }

    // Google sends the ID with any token, so one for the basic profile scope fetches it.
    private fun accountId(account: Account): String =
        manager.getUserData(account, ACCOUNT_ID)
            ?: token(account, "oauth2:https://www.googleapis.com/auth/userinfo.profile").accountId
            ?: throw AuthException("ServiceUnavailable")

    private fun cached(account: Account, scope: String): AppToken? {
        val value = manager.peekAuthToken(account, scope) ?: return null
        val expiresAt = manager.getUserData(account, expiryKey(scope))?.toLong() ?: return null
        if (expiresAt - EXPIRY_MARGIN_SECONDS < System.currentTimeMillis() / 1000) return null
        val scopes = manager.getUserData(account, scopesKey(scope)).orEmpty().split(' ')
        return AppToken(value, expiresAt, scopes, manager.getUserData(account, ACCOUNT_ID))
    }

    private fun expiryKey(scope: String) = "expiry:$scope"

    private fun scopesKey(scope: String) = "scopes:$scope"
}
