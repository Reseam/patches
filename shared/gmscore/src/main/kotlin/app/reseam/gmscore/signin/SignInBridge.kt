// SPDX-FileCopyrightText: 2013-2026 microG Project Team
// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: Apache-2.0

package app.reseam.gmscore.signin

import android.os.Build
import android.telephony.TelephonyManager
import android.view.inputmethod.InputMethodManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import org.json.JSONArray

// FIDO2's ErrorCode.NOT_SUPPORTED_ERR.
private const val FIDO2_NOT_SUPPORTED = 9

/** What the page asks of its Android host. Calls for steps a phone alone cannot take answer empty. */
@Suppress("unused")
internal class SignInBridge(private val page: SignInActivity, private val webView: WebView) {
    @JavascriptInterface fun showView() = page.showPage()

    @JavascriptInterface fun closeView() = page.closePage(EMBEDDED_SETUP_URL)

    @JavascriptInterface fun skipLogin() = page.runOnUiThread { page.finish() }

    @JavascriptInterface fun getAndroidId(): String = androidId(page)

    @JavascriptInterface fun getPlayServicesVersionCode(): Int = playServicesVersion(page)

    @JavascriptInterface fun getAuthModuleVersionCode(): Int = playServicesVersion(page)

    @JavascriptInterface fun getBuildVersionSdk(): Int = Build.VERSION.SDK_INT

    @JavascriptInterface fun getDeviceDataVersionInfo(): Int = 1

    @JavascriptInterface fun getDeviceContactsCount(): Int = -1

    @JavascriptInterface fun getAccounts(): String = JSONArray(GoogleAccounts(page).list().map { it.name }).toString()

    @JavascriptInterface fun getAllowedDomains(): String = "[]"

    @JavascriptInterface fun getFactoryResetChallenges(): String = "[]"

    @JavascriptInterface fun getPhoneNumber(): String? = null

    @JavascriptInterface fun fetchVerifiedPhoneNumber(): String? = null

    @JavascriptInterface fun getSimSerial(): String? = null

    @JavascriptInterface fun getSimState(): Int = TelephonyManager.SIM_STATE_UNKNOWN

    @JavascriptInterface fun hasPhoneNumber(): Boolean = false

    @JavascriptInterface fun hasTelephony(): Boolean = false

    @JavascriptInterface fun isUserOwner(): Boolean = true

    @JavascriptInterface fun showKeyboard() = page.runOnUiThread {
        page.getSystemService(InputMethodManager::class.java).showSoftInput(webView, InputMethodManager.SHOW_IMPLICIT)
    }

    @JavascriptInterface fun hideKeyboard() = page.runOnUiThread {
        page.getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(webView.windowToken, 0)
    }

    @JavascriptInterface fun addAccount(json: String) = Unit

    @JavascriptInterface fun attemptLogin(accountName: String, password: String) = Unit

    @JavascriptInterface fun backupSyncOptIn(accountName: String) = Unit

    @JavascriptInterface fun clearOldLoginAttempts() = Unit

    @JavascriptInterface fun fetchIIDToken(entity: String) = Unit

    // The page holds each step for a minute waiting for a DroidGuard result, and Play services
    // gives none to a renamed app. Answering empty right away is what the page settles for then.
    @JavascriptInterface fun getDroidGuardResult(challenge: String) = page.runOnUiThread {
        webView.evaluateJavascript("window.setDgResult('')", null)
    }

    @JavascriptInterface fun goBack() = Unit

    @JavascriptInterface fun launchEmergencyDialer() = Unit

    @JavascriptInterface fun log(message: String) = Unit

    @JavascriptInterface fun notifyOnTermsOfServiceAccepted() = Unit

    @JavascriptInterface fun setAccountIdentifier(accountName: String) = Unit

    @JavascriptInterface fun setAllActionsEnabled(enabled: Boolean) = Unit

    @JavascriptInterface fun setBackButtonEnabled(enabled: Boolean) = Unit

    @JavascriptInterface fun setNewAccountCreated() = Unit

    @JavascriptInterface fun setPrimaryActionEnabled(enabled: Boolean) = Unit

    @JavascriptInterface fun setPrimaryActionLabel(label: String, icon: Int) = Unit

    @JavascriptInterface fun setSecondaryActionEnabled(enabled: Boolean) = Unit

    @JavascriptInterface fun setSecondaryActionLabel(label: String, icon: Int) = Unit

    @JavascriptInterface fun startAfw() = Unit

    // A passkey or security key step waits on Play services' FIDO2 stack, which the app does not have,
    // and Android keeps google.com passkeys to Google's own apps. Refusing at once lets the page offer
    // the account's other ways to verify instead of waiting forever.
    @JavascriptInterface fun startFido2SignRequest(request: String) = page.runOnUiThread {
        webView.evaluateJavascript("window.setFido2SkResult({errorCode: $FIDO2_NOT_SUPPORTED})", null)
    }

    @JavascriptInterface fun sendFido2SkUiEvent(event: String) = Unit

    @JavascriptInterface fun cancelFido2SignRequest() = Unit
}
