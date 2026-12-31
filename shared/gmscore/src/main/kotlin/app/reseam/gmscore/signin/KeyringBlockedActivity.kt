// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.mainThreadHandler
import app.reseam.gmscore.clearSystemBars
import app.reseam.gmscore.openScreen
import app.reseam.gmscore.restartApp
import app.reseam.gmscore.settings.GmsCoreStrings
import app.reseam.runtime.Export
import kotlin.concurrent.thread

private const val RETRY_MILLIS = 2_000L

/** Set when a sign-in waits for Reseam Keyring, and not just the app's start. */
internal const val EXTRA_SIGN_IN = "signIn"

/**
 * Asks the user to let Reseam Keyring start and reach Google, and goes on with the sign-in that needed it once it does.
 * Phones that keep apps from starting each other's services still let them open screens, so that is tried before asking.
 */
@Export
class KeyringBlockedActivity : Activity() {
    private val account = waitingAccount.also { waitingAccount = null }
    private var dialog: Dialog? = null
    private var start: KeyringStart? = null
    private var replacing = false
    private var resumed = false
    private var opening = false
    private val handler = mainThreadHandler()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        clearSystemBars()
        if (savedInstanceState != null || !keyringBlocked) return
        opening = true
        @Suppress("DEPRECATION")
        startActivityForResult(keyringScreen(), 0)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        opening = false
    }

    override fun onResume() {
        super.onResume()
        if (opening) return
        explain()
        resumed = true
        start = KeyringStart(this) { keyringOffline?.let(::retry) ?: allowed() }
    }

    // Tried until it gets through: a phone can take a moment to apply a changed setting.
    private fun retry(request: KeyringRequest) {
        thread {
            val reached = keyringReaches(request)
            runOnUiThread {
                when {
                    !resumed -> Unit
                    reached -> allowed()
                    else -> handler.postDelayed({ retry(request) }, RETRY_MILLIS)
                }
            }
        }
    }

    private fun allowed() {
        // The app stays on its offline screen after the failed tokens, until it starts again.
        if (!intent.getBooleanExtra(EXTRA_SIGN_IN, false)) return restartApp()
        account?.done() ?: addAccountAfterRestart(application)
        finish()
    }

    override fun onPause() {
        resumed = false
        handler.removeCallbacksAndMessages(null)
        start?.stop()
        super.onPause()
    }

    override fun onDestroy() {
        replacing = true
        dialog?.dismiss()
        account?.cancel(false)
        super.onDestroy()
    }

    // Rebuilt on each return: the user may have changed what the phone allows.
    private fun explain() {
        replacing = true
        dialog?.dismiss()
        replacing = false
        val builder = ReseamPatches.bundle().ui(this).dialog()
            .title(GmsCoreStrings.keyringBlockedTitle)
            .dismissAction(getText(android.R.string.cancel))
            .onDismiss { if (!replacing) finish() }
        dialog = if (canExemptKeyring()) {
            builder.message(GmsCoreStrings.keyringBlockedAllowMessage)
                .action(GmsCoreStrings.keyringBlockedAllow) { leaveFor(keyringExemption()) }
        } else {
            builder.message(GmsCoreStrings.keyringBlockedMessage)
                .action(GmsCoreStrings.keyringBlockedOpenSettings) {
                    leaveFor(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", KEYRING_PACKAGE, null)))
                }
        }.show()
    }

    private fun leaveFor(screen: Intent) {
        replacing = true
        openScreen(screen)
    }
}
