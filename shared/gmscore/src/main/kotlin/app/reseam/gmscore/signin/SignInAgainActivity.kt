// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.accounts.AccountManager
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import app.reseam.bundle.ReseamPatches
import app.reseam.gmscore.clearSystemBars
import app.reseam.gmscore.settings.GmsCoreStrings
import app.reseam.runtime.Export

private var asked = false

/** Whether the app still holds the account of an earlier login, but Reseam Keyring has none for it. */
internal fun isSignedOut(context: Context) = accountsToMove(context).isNotEmpty() && GoogleAccounts(context).signedIn().isEmpty()

/** Asks at every start while no account works, as the app then has nothing but its downloads to show. */
internal fun askToSignInAgain(activity: Activity) {
    if (asked || !isSignedOut(activity)) return
    asked = true
    activity.startActivity(Intent(activity, SignInAgainActivity::class.java))
}

/** Asks for a new sign-in to an account the app kept itself before Reseam Keyring, or that Google no longer accepts. */
@Export
class SignInAgainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        clearSystemBars()
        // Google's apps explain a refused account themselves before they open this.
        if (!isSignedOut(this)) return signIn()
        var signingIn = false
        ReseamPatches.bundle().ui(this).dialog()
            .title(GmsCoreStrings.signInAgainTitle)
            .message(GmsCoreStrings.signInAgainMessage)
            .dismissAction(GmsCoreStrings.signInAgainLater)
            .action(GmsCoreStrings.signInAgainSignIn) {
                signingIn = true
                signIn()
            }
            .onDismiss { if (!signingIn) finish() }
            .show()
    }

    private fun signIn() {
        addAccount(AccountManager.get(this), ACCOUNT_TYPE, null, null, null, this, { finish() }, null)
    }
}
