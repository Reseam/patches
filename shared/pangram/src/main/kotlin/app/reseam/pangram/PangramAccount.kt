// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.pangram

import android.app.Activity
import app.reseam.ailabels.CheckEvents
import app.reseam.ailabels.DetectorException
import app.reseam.bundle.Logger
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.openUrl
import app.reseam.bundle.postToMainThread
import app.reseam.bundle.resumedActivity
import app.reseam.bundle.showToast
import app.reseam.pangram.settings.PangramStrings
import java.util.concurrent.Executors

/** Signing in to and out of Pangram, and what Pangram asks the user to agree to. */
internal object PangramAccount {
    private const val CONSENT_URL = "https://www.pangram.com/chrome/consent"

    private val thread = Executors.newSingleThreadExecutor()

    fun open(activity: Activity) {
        val session = Session.id ?: return showSignedOut(activity)
        thread.execute {
            val account = runCatching { loadAccount(session) }
            postToMainThread {
                account
                    .onSuccess { showAccount(activity, it) }
                    .onFailure { error ->
                        if (error is DetectorException.SignedOut) {
                            signOut()
                            showSignedOut(activity)
                        } else {
                            Logger.warn(error) { "Loading the Pangram account failed" }
                            activity.showToast(PangramStrings.pangramUnavailable)
                        }
                    }
            }
        }
    }

    /** Plans start and end outside the app, so the signed-in plan is read again each time the app starts. */
    fun refreshPlan() {
        val session = Session.id ?: return
        thread.execute {
            runCatching { loadAccount(session) }.onFailure { error ->
                if (error is DetectorException.SignedOut) signOut()
                else Logger.warn(error) { "Loading the Pangram account failed" }
            }
        }
    }

    fun askImageConsent(activity: Activity) {
        ReseamPatches.bundle().ui(activity).dialog()
            .title(PangramStrings.pangramImageConsentTitle)
            .message(PangramStrings.pangramImageConsentMessage)
            .dismissAction(PangramStrings.pangramClose)
            .action(PangramStrings.pangramImageConsentTerms) { activity.openUrl(CONSENT_URL) }
            .action(PangramStrings.pangramImageConsentAgree) { thread.execute(ImageChecks::agree) }
            .show()
    }

    private fun finishSignIn(activity: Activity, session: String) {
        thread.execute {
            val account = runCatching { PangramApi.account(session) }
                .onFailure { Logger.warn(it) { "Loading the Pangram account failed" } }
                .getOrElse { return@execute activity.showToast(PangramStrings.pangramSignInFailed) }
            Session.save(session)
            Session.savePlan(account.planActive)
            CheckEvents.notifyChanged()
            activity.showToast(PangramStrings.pangramSignedIn)
            if (!account.feedConsentAnswered) postToMainThread { askFeedConsent(session) }
        }
    }

    /** Pangram asks once whether feed posts may be checked; its extension asks the same. */
    private fun askFeedConsent(session: String) {
        val activity = resumedActivity() ?: return
        val answer = { agree: Boolean ->
            thread.execute {
                runCatching { PangramApi.answerFeedConsent(session, agree) }
                    .onFailure { Logger.warn(it) { "Answering Pangram's feed consent failed" } }
            }
        }
        ReseamPatches.bundle().ui(activity).dialog()
            .title(PangramStrings.pangramFeedConsentTitle)
            .message(PangramStrings.pangramFeedConsentMessage)
            .action(PangramStrings.pangramFeedConsentDecline) { answer(false) }
            .action(PangramStrings.pangramFeedConsentAgree) { answer(true) }
            .show()
    }

    private fun loadAccount(session: String): Account =
        PangramApi.account(session).also {
            Session.savePlan(it.planActive)
            CheckEvents.notifyChanged()
        }

    private fun signOut() {
        Session.signOut()
        SignInPage.forgetUser()
        CheckEvents.notifyChanged()
    }

    private fun showSignedOut(activity: Activity) {
        ReseamPatches.bundle().ui(activity).dialog()
            .title(NAME)
            .message(PangramStrings.pangramSignedOutMessage)
            .dismissAction(PangramStrings.pangramClose)
            .action(PangramStrings.pangramSignIn) { SignInPage(activity) { finishSignIn(activity, it) }.show() }
            .show()
    }

    private fun showAccount(activity: Activity, account: Account) {
        val plan =
            if (account.planActive) PangramStrings.pangramPlan(account.planName.orEmpty(), account.creditsRemaining)
            else PangramStrings.pangramNoPlan
        ReseamPatches.bundle().ui(activity).dialog()
            .title(PangramStrings.pangramSignedInAs(account.email))
            .message(plan)
            .dismissAction(PangramStrings.pangramClose)
            .action(PangramStrings.pangramSignOut) { signOut() }
            .show()
    }
}
