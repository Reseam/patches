// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("BrowserLogin")

package app.reseam.redditclient

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.ViewTreeObserver
import android.webkit.WebView
import app.reseam.runtime.Export

private const val CUSTOM_TAB_SESSION = "android.support.customtabs.extra.SESSION"
private const val AUTH_TAB = "androidx.browser.auth.extra.LAUNCH_AUTH_TAB"
private const val AUTH_TAB_SCHEME = "androidx.browser.auth.extra.REDIRECT_SCHEME"

private var login: Login? = null

/**
 * Takes the place of [page] loading Reddit's login at [url], where Google's login cannot finish. The browser shows it,
 * and [page] is told the address Reddit returns to as if it had gone there. Without a login, [page] loads [url] itself.
 */
@Export
fun open(page: WebView, url: String) {
    // Older versions cannot tell the page's WebViewClient.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return page.loadUrl(url)
    login = Login(page, url).also(page.viewTreeObserver::addOnWindowFocusChangeListener)
    page.context.startActivity(Intent(page.context, BrowserLoginActivity::class.java))
}

/** Waits for the login screen to be back in front, as the apps ignore an answer before that. */
private class Login(private val page: WebView, val url: String) : ViewTreeObserver.OnWindowFocusChangeListener {
    private var finished = false
    private var answer: String? = null

    fun finish(address: Uri?) {
        finished = true
        // Some apps stay on the empty login screen when they hear that the user declined.
        answer = address?.takeIf { it.getQueryParameter("code") != null }?.toString()
        login = null
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        if (!hasFocus || !finished) return
        page.viewTreeObserver.removeOnWindowFocusChangeListener(this)
        // An app may close the login screen on the answer, which Android does not survive during a focus change.
        page.post {
            @Suppress("DEPRECATION")
            answer?.let { page.webViewClient.shouldOverrideUrlLoading(page, it) } ?: page.loadUrl(url)
        }
    }
}

/**
 * Sits below the browser's tab. A browser with Auth Tab returns the address as a result, any other opens it as a link,
 * which brings this activity back and closes the tab above it.
 */
@Export
class BrowserLoginActivity : Activity() {
    private var opened = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (login == null) finish()
    }

    override fun onResume() {
        super.onResume()
        if (opened) finishWith(null) else login?.let { openTab(it.url) }
        opened = true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.data?.let(::finishWith)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        data?.data?.let(::finishWith)
    }

    private fun openTab(url: String) {
        // Chrome hands the login's redirects to Reddit's own app, unless the request names Chrome.
        val anyPage = Intent(Intent.ACTION_VIEW, Uri.fromParts("http", "", null)).addCategory(Intent.CATEGORY_BROWSABLE)
        val browser = packageManager.resolveActivity(anyPage, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
            ?: return finishWith(null)
        // Some apps ask for an older page, made for desktops or long redirected.
        val page = Uri.parse(url).buildUpon().authority("www.reddit.com").path("/api/v1/authorize").build()
        val tab = Intent(Intent.ACTION_VIEW, page)
            .setPackage(browser)
            .putExtras(Bundle().apply { putBinder(CUSTOM_TAB_SESSION, null) })
            .putExtra(AUTH_TAB, true)
            .putExtra(AUTH_TAB_SCHEME, Uri.parse(redirectUri()).scheme)
        try {
            startActivityForResult(tab, 0)
        } catch (_: ActivityNotFoundException) {
            finishWith(null)
        }
    }

    private fun finishWith(address: Uri?) {
        login?.finish(address)
        finish()
    }
}
