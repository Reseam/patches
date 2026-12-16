// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.accounts.AccountManager
import android.app.Activity
import android.app.Dialog
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import app.reseam.bundle.Logger
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.mainThreadHandler
import app.reseam.bundle.showToast
import app.reseam.gmscore.clearSystemBars
import app.reseam.gmscore.openScreen
import app.reseam.gmscore.settings.GmsCoreStrings
import app.reseam.runtime.Export
import app.reseam.runtime.ui.Ui
import java.io.IOException
import kotlin.concurrent.thread

private const val README_URL = "https://git.reseam.app/reseam/keyring"
private const val MANAGER_PACKAGE = "app.reseam.manager"
private const val INSTALL_HELPER = "app.reseam.manager.action.INSTALL_HELPER"
private const val EXTRA_ASSET = "asset"
private const val LISTED_CHECK_MILLIS = 100L

private var setup: SignInSetupActivity? = null

/**
 * Explains and runs the one-time install of Reseam Keyring, over the screen that asked for an account.
 * Reseam Manager installs it when it can, as the app itself first needs the user to let it install others.
 */
@Export
class SignInSetupActivity : Activity() {
    private val handler = mainThreadHandler()
    private var account = waitingAccount.also { waitingAccount = null }
    private var dialog: Dialog? = null
    private var needsPermission = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        clearSystemBars()
        setup = this
        explain()
    }

    // Android drops the install while it asks the user to allow this app to install others.
    override fun onResume() {
        super.onResume()
        if (needsPermission && packageManager.canRequestPackageInstalls()) install()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        dialog?.dismiss()
        account?.cancel(false)
        if (setup === this) setup = null
        super.onDestroy()
    }

    private fun explain() {
        val ui = ReseamPatches.bundle().ui(this)
        var continued = false
        dialog = ui.dialog()
            .icon(ui.theme.logo)
            .title(GmsCoreStrings.signInSetupTitle)
            .message(GmsCoreStrings.signInSetupMessage(applicationInfo.loadLabel(packageManager).toString()))
            .view(learnMore(ui))
            .dismissAction(getText(android.R.string.cancel))
            .action(GmsCoreStrings.signInSetupContinue) {
                continued = true
                // It stays up behind Android's installer, which can close without reporting back.
                explain()
                requestKeyring()
            }
            .onDismiss { if (!continued) finish() }
            .show()
    }

    private fun learnMore(ui: Ui): View {
        val button = ui.button(GmsCoreStrings.signInSetupLearnMore) { openScreen(Intent(Intent.ACTION_VIEW, Uri.parse(README_URL))) }
        button.setPadding(0, button.paddingTop, 0, button.paddingBottom)
        return LinearLayout(this).apply { addView(button) }
    }

    private fun requestKeyring() {
        val manager = Intent(INSTALL_HELPER).setPackage(MANAGER_PACKAGE).putExtra(EXTRA_ASSET, KEYRING_ASSET)
        when {
            keyringStatus() == KeyringStatus.FAKE -> showToast(GmsCoreStrings.signInSetupNameTaken)
            manager.resolveActivity(packageManager) != null -> startActivityForResult(manager, 0)
            else -> install()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        when (resultCode) {
            RESULT_OK -> addOnceListed()
            RESULT_CANCELED -> Unit
            else -> install()
        }
    }

    private fun install() {
        needsPermission = !packageManager.canRequestPackageInstalls()
        thread {
            try {
                installKeyring(installStatus())
            } catch (exception: IOException) {
                showFailure(exception.message)
            }
        }
    }

    private fun installStatus(): PendingIntent {
        // The installer writes its answer into the intent.
        val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        return PendingIntent.getBroadcast(
            this, 0, Intent(this, SignInInstallReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or mutable,
        )
    }

    @Suppress("DEPRECATION")
    internal fun onInstallStatus(result: Intent) {
        when (result.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> startActivity(result.getParcelableExtra(Intent.EXTRA_INTENT))
            PackageInstaller.STATUS_SUCCESS -> addOnceListed()
            PackageInstaller.STATUS_FAILURE_ABORTED -> Unit
            else -> showFailure(result.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))
        }
    }

    private fun showFailure(reason: String?) {
        Logger.error { "Could not install Reseam Keyring: $reason" }
        showToast(GmsCoreStrings.signInSetupFailed)
    }

    // Android lists a new app's account type shortly after installing it, and adding an account fails before that.
    private fun addOnceListed() {
        if (AccountManager.get(this).authenticatorTypes.none { it.type == ACCOUNT_TYPE }) {
            handler.postDelayed(::addOnceListed, LISTED_CHECK_MILLIS)
            return
        }
        startKeyring({
            account?.done() ?: addAccountAfterRestart()
            finish()
        }) {
            waitingAccount = account
            account = null
            startActivity(Intent(this, KeyringBlockedActivity::class.java))
            finish()
        }
    }

    // Allowing an app to install others can restart it, which loses the call that asked for an account.
    private fun addAccountAfterRestart() {
        val app = application
        AccountManager.get(app).addAccount(ACCOUNT_TYPE, null, null, null, null, { added ->
            @Suppress("DEPRECATION")
            val signIn = added.result.getParcelable<Intent>(AccountManager.KEY_INTENT)!!
            app.startActivity(signIn.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }, null)
    }
}

@Export
class SignInInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        setup?.onInstallStatus(intent)
    }
}
