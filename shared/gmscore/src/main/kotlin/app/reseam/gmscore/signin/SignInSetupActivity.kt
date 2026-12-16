// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.accounts.AccountManager
import android.app.Activity
import android.app.Dialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import app.reseam.bundle.Logger
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.mainThreadHandler
import app.reseam.bundle.showToast
import app.reseam.gmscore.clearSystemBars
import app.reseam.gmscore.openScreen
import app.reseam.gmscore.settings.GmsCoreStrings
import app.reseam.runtime.Export
import app.reseam.runtime.ui.BrandDialog
import app.reseam.runtime.ui.Ui
import java.io.IOException
import kotlin.concurrent.thread

private const val README_URL = "https://git.reseam.app/reseam/keyring"
private const val LISTED_CHECK_MILLIS = 100L
private const val PROMPT_TIMEOUT_MILLIS = 5_000L
private const val RESULT_TIMEOUT_MILLIS = 3_000L
private const val STATE_NEEDS_PERMISSION = "needsPermission"

/** Set when the screen before this one said why Reseam Keyring is needed, so its install starts right away. */
internal const val EXTRA_EXPLAINED = "explained"

/** Set to update an older Reseam Keyring, which nothing waits for. */
internal const val EXTRA_UPDATE = "update"

private var setup: SignInSetupActivity? = null

/**
 * Explains and runs the install of Reseam Keyring over the screen that asked for an account, or its update.
 * Reseam Manager installs it when it can, as the app itself first needs the user to let it install others.
 */
@Export
class SignInSetupActivity : Activity() {
    private val handler = mainThreadHandler()
    private val updating by lazy { intent.getBooleanExtra(EXTRA_UPDATE, false) }
    private var account = waitingAccount.also { waitingAccount = null }
    private var dialog: Dialog? = null
    private var needsPermission = false
    private var start: KeyringStart? = null
    private var installed = false
    private var installing = false
    private var left = false

    /** Some phones never show the prompt of an install another app starts, but do show their own installer. */
    private val openPhoneInstaller = Runnable {
        abandonKeyringInstall()
        // That installer asks for the permission and goes on by itself.
        needsPermission = false
        openScreen(keyringInstallerIntent())
    }

    /** An installer can close without reporting back. */
    private val explainAgain = Runnable(::explain)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        clearSystemBars()
        setup = this
        // Allowing this app to install others can restart it.
        needsPermission = savedInstanceState?.getBoolean(STATE_NEEDS_PERMISSION) == true
        explain()
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_EXPLAINED, false)) requestKeyring()
    }

    // Android drops the install while it asks the user to allow this app to install others.
    override fun onResume() {
        super.onResume()
        when {
            keyringStatus() == KeyringStatus.READY -> addOnceListed()
            needsPermission && packageManager.canRequestPackageInstalls() -> install()
            installing && left -> handler.postDelayed(explainAgain, RESULT_TIMEOUT_MILLIS)
        }
    }

    // Whatever covers this screen is the prompt, or something the user opened.
    override fun onPause() {
        handler.removeCallbacks(openPhoneInstaller)
        handler.removeCallbacks(explainAgain)
        left = true
        super.onPause()
    }

    override fun onSaveInstanceState(state: Bundle) {
        super.onSaveInstanceState(state)
        state.putBoolean(STATE_NEEDS_PERMISSION, needsPermission)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        start?.stop()
        dialog?.dismiss()
        account?.cancel(false)
        if (setup === this) setup = null
        super.onDestroy()
    }

    private fun explain() {
        installing = false
        val ui = ReseamPatches.bundle().ui(this)
        if (updating) {
            show(
                ui.dialog()
                    .icon(ui.theme.logo)
                    .title(GmsCoreStrings.keyringUpdateTitle)
                    .message(GmsCoreStrings.keyringUpdateMessage)
                    .dismissAction(GmsCoreStrings.signInAgainLater)
                    .action(GmsCoreStrings.keyringUpdateAction, ::continueSetup),
            )
            return
        }
        val popup = ui.dialog()
            .icon(ui.theme.logo)
            .title(GmsCoreStrings.signInSetupTitle)
            .message(GmsCoreStrings.signInSetupMessage(applicationInfo.loadLabel(packageManager).toString()))
            .view(learnMore(ui))
            .dismissAction(getText(android.R.string.cancel))
            .action(GmsCoreStrings.signInSetupContinue, ::continueSetup)
        show(popup)
    }

    private fun continueSetup() {
        explain()
        requestKeyring()
    }

    private fun showInstalling() {
        installing = true
        left = false
        val ui = ReseamPatches.bundle().ui(this)
        show(
            ui.dialog()
                .icon(ui.theme.logo)
                .title(GmsCoreStrings.signInSetupInstalling)
                .view(ProgressBar(this).apply { indeterminateTintList = ColorStateList.valueOf(ui.colors.primary) })
                .dismissAction(getText(android.R.string.cancel)),
        )
    }

    /** Closes the popup before it, and this screen when the user closes [popup]. */
    private fun show(popup: BrandDialog.Builder) {
        val before = dialog
        dialog = popup.run {
            var shown: Dialog? = null
            onDismiss {
                if (dialog !== shown) return@onDismiss
                if (updating && !installed) declineKeyringUpdate()
                finish()
            }
            show().also { shown = it }
        }
        before?.dismiss()
    }

    private fun learnMore(ui: Ui): View {
        val button = ui.button(GmsCoreStrings.signInSetupLearnMore) { openScreen(Intent(Intent.ACTION_VIEW, Uri.parse(README_URL))) }
        button.setPadding(0, button.paddingTop, 0, button.paddingBottom)
        return LinearLayout(this).apply { addView(button) }
    }

    private fun requestKeyring() {
        val manager = managerInstall()
        when {
            keyringStatus() == KeyringStatus.FAKE -> showToast(GmsCoreStrings.signInSetupNameTaken)
            manager != null -> startActivityForResult(manager, 0)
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
        showInstalling()
        needsPermission = !packageManager.canRequestPackageInstalls()
        handler.removeCallbacks(openPhoneInstaller)
        handler.postDelayed(openPhoneInstaller, PROMPT_TIMEOUT_MILLIS)
        thread {
            try {
                installKeyring(installStatus(Intent(this, SignInInstallReceiver::class.java)))
            } catch (exception: IOException) {
                showFailure(exception.message)
            }
        }
    }

    @Suppress("DEPRECATION")
    internal fun onInstallStatus(result: Intent) {
        when (result.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> startActivity(result.getParcelableExtra(Intent.EXTRA_INTENT))
            PackageInstaller.STATUS_SUCCESS -> addOnceListed()
            PackageInstaller.STATUS_FAILURE_ABORTED -> if (installing && left) explain()
            else -> showFailure(result.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))
        }
    }

    private fun showFailure(reason: String?) {
        handler.removeCallbacks(openPhoneInstaller)
        Logger.error { "Could not install Reseam Keyring: $reason" }
        showToast(GmsCoreStrings.signInSetupFailed)
        handler.post(explainAgain)
    }

    /** Closes Android's settings, which stay open above this screen after the user allowed the install there. */
    private fun returnToFront() = startActivity(Intent(this, javaClass).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))

    // Android lists a new app's account type shortly after installing it, and adding an account fails before that.
    private fun addOnceListed() {
        if (installed) return
        if (updating) {
            installed = true
            returnToFront()
            return finish()
        }
        if (AccountManager.get(this).authenticatorTypes.none { it.type == ACCOUNT_TYPE }) {
            handler.postDelayed(::addOnceListed, LISTED_CHECK_MILLIS)
            return
        }
        installed = true
        returnToFront()
        start = KeyringStart(this) {
            account?.done() ?: addAccountAfterRestart(application)
            finish()
        }.orBlocked {
            waitingAccount = account
            account = null
            startActivity(Intent(this, KeyringBlockedActivity::class.java).putExtra(EXTRA_SIGN_IN, true))
            finish()
        }
    }
}

@Export
class SignInInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        setup?.onInstallStatus(intent)
    }
}
