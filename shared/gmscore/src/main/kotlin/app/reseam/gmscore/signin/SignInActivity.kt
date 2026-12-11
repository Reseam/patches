// SPDX-FileCopyrightText: 2013-2026 microG Project Team
// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: Apache-2.0

package app.reseam.gmscore.signin

import android.accounts.Account
import android.accounts.AccountAuthenticatorResponse
import android.accounts.AccountManager
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.ProgressBar
import app.reseam.bundle.Logger
import app.reseam.bundle.showToast
import app.reseam.gmscore.settings.GmsCoreStrings
import app.reseam.gmscore.themedDialog
import app.reseam.runtime.Export
import java.io.IOException
import java.util.Locale
import kotlin.concurrent.thread

internal const val EMBEDDED_SETUP_URL = "https://accounts.google.com/EmbeddedSetup"
private const val PROGRAMMATIC_AUTH_URL = "https://accounts.google.com/o/oauth2/programmatic_auth"
private const val GOOGLE_SUITE_URL = "https://accounts.google.com/signin/continue"
private const val OAUTH_TOKEN_COOKIE = "oauth_token"
internal const val NEW_ACCOUNT = "new_account"

/**
 * Google's Android sign-in page, which hands Play services an `oauth_token` cookie once the user is
 * through. The page drives its host over the `mm` JavaScript bridge. Accounts other patched apps
 * share are offered first, unless [NEW_ACCOUNT] says the caller already offered them.
 */
@Export
class SignInActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var progress: ProgressBar
    private var response: AccountAuthenticatorResponse? = null
    private val accounts by lazy { GoogleAccounts(this) }
    private var finished = false

    @SuppressLint("SetJavaScriptEnabled", "AddJavascriptInterface")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        response = intent.getParcelableExtra(AccountManager.KEY_ACCOUNT_AUTHENTICATOR_RESPONSE)
        progress = ProgressBar(this)
        webView = WebView(this).apply {
            visibility = View.INVISIBLE
            settings.apply {
                userAgentString = "$userAgentString MinuteMaid"
                javaScriptEnabled = true
                setSupportMultipleWindows(false)
                allowFileAccess = false
                setSupportZoom(false)
                useWideViewPort = false
            }
            addJavascriptInterface(SignInBridge(this@SignInActivity, this), "mm")
            webViewClient = PageClient()
        }
        setContentView(FrameLayout(this).apply {
            fitsSystemWindows = true
            addView(webView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            addView(progress, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        })
        val shared = if (intent.getBooleanExtra(NEW_ACCOUNT, false)) emptyList() else accounts.shared()
        if (shared.isEmpty()) loadPage() else chooseAccount(shared, { add { accounts.adopt(it) } }, ::loadPage, ::finish)
    }

    private fun loadPage() = CookieManager.getInstance().apply {
        setAcceptCookie(true)
        removeAllCookies { webView.loadUrl(setupUrl(Locale.getDefault())) }
    }

    override fun onDestroy() {
        if (!finished) response?.onError(AccountManager.ERROR_CODE_CANCELED, "Canceled")
        webView.destroy()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.isVisible() && webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }

    private fun setupUrl(locale: Locale): String =
        Uri.parse(EMBEDDED_SETUP_URL).buildUpon()
            .appendQueryParameter("source", "android")
            .appendQueryParameter("xoauth_display_name", "Android Device")
            .appendQueryParameter("lang", locale.language)
            .appendQueryParameter("cc", locale.country.lowercase(Locale.ROOT))
            .appendQueryParameter("langCountry", locale.toString().lowercase(Locale.ROOT))
            .appendQueryParameter("hl", locale.toLanguageTag())
            .appendQueryParameter("tmpl", "new_account")
            .build().toString()

    internal fun showPage() = runOnUiThread {
        webView.visibility = View.VISIBLE
        progress.visibility = View.GONE
    }

    internal fun closePage(url: String) = runOnUiThread {
        if (finished) return@runOnUiThread
        webView.visibility = View.INVISIBLE
        progress.visibility = View.VISIBLE
        val oauthToken = CookieManager.getInstance().getCookie(url).orEmpty().split(';')
            .map { it.trim().split('=', limit = 2) }
            .firstOrNull { it.size == 2 && it[0] == OAUTH_TOKEN_COOKIE }?.get(1)
            ?: return@runOnUiThread fail(IOException("The sign-in page set no $OAUTH_TOKEN_COOKIE cookie"))
        add { accounts.add(oauthToken) }
    }

    private fun add(account: () -> Account) = thread {
        try {
            val added = account()
            runOnUiThread { succeed(added.name, added.type) }
        } catch (exception: IOException) {
            runOnUiThread { fail(exception) }
        }
    }

    private fun succeed(name: String, type: String) {
        finished = true
        response?.onResult(Bundle().apply {
            putString(AccountManager.KEY_ACCOUNT_NAME, name)
            putString(AccountManager.KEY_ACCOUNT_TYPE, type)
        })
        setResult(RESULT_OK, Intent().putExtra(AccountManager.KEY_ACCOUNT_NAME, name))
        finish()
    }

    private fun fail(exception: IOException) {
        showSignInFailure(exception)
        finish()
    }

    private fun View.isVisible() = visibility == View.VISIBLE

    private inner class PageClient : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String) {
            val uri = Uri.parse(url)
            if (uri.fragment == "identifier" || uri.path.orEmpty().endsWith("/identifier")) showPage()
            when {
                uri.fragment == "close" || url.startsWith(GOOGLE_SUITE_URL) -> closePage(EMBEDDED_SETUP_URL)
                url.startsWith(PROGRAMMATIC_AUTH_URL) -> closePage(PROGRAMMATIC_AUTH_URL)
            }
        }
    }
}

internal fun Context.chooseAccount(accounts: List<Account>, choose: (Account) -> Unit, addAnother: () -> Unit, cancel: () -> Unit) {
    themedDialog()
        .setTitle(GmsCoreStrings.googleSignInChooseAccount)
        .setItems((accounts.map { it.name } + GmsCoreStrings.googleSignInAddAccount).toTypedArray()) { _, index ->
            accounts.getOrNull(index)?.let(choose) ?: addAnother()
        }
        .setOnCancelListener { cancel() }
        .show()
}

internal fun Context.showSignInFailure(exception: IOException) {
    Logger.error(exception) { "Google sign-in failed" }
    showToast(GmsCoreStrings.googleSignInFailed((exception as? AuthException)?.error ?: exception.message.orEmpty()))
}
