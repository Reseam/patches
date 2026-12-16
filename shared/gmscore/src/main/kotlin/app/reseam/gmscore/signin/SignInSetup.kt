// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SignInSetup")

package app.reseam.gmscore.signin

import android.accounts.AccountManager
import android.accounts.AccountManagerCallback
import android.accounts.AccountManagerFuture
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import app.reseam.bundle.mainThreadHandler
import app.reseam.runtime.Export

/**
 * Takes the place of the app's AccountManager.addAccount calls. Reseam Keyring, the app that holds
 * the Google accounts, is installed first when it is missing or older than the copy this app ships.
 */
@Export
fun addAccount(
    manager: AccountManager,
    type: String,
    tokenType: String?,
    features: Array<String>?,
    options: Bundle?,
    activity: Activity?,
    callback: AccountManagerCallback<Bundle>?,
    handler: Handler?,
): AccountManagerFuture<Bundle> {
    val add = { manager.addAccount(type, tokenType, features, options, activity, callback, handler) }
    if (type != ACCOUNT_TYPE || activity == null) return add()
    val account = AccountAfterSetup(add) { canceled -> callback?.let { (handler ?: mainThreadHandler()).post { it.run(canceled) } } }
    val askFirst = { screen: Class<out Activity> ->
        waitingAccount = account
        activity.startActivity(Intent(activity, screen))
    }
    if (activity.keyringStatus() == KeyringStatus.READY) {
        activity.startKeyring(account::done) { askFirst(KeyringBlockedActivity::class.java) }
    } else {
        askFirst(SignInSetupActivity::class.java)
    }
    return account
}
