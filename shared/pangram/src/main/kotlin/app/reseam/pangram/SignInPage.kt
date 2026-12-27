// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.pangram

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.postToMainThread

/**
 * The page Pangram's browser extension signs in on. Only its session works on [PangramApi], and it hands that session
 * to its own window, so the app has to show the page itself.
 */
@SuppressLint("SetJavaScriptEnabled", "AddJavascriptInterface")
internal class SignInPage(activity: Activity, private val onSession: (String) -> Unit) {
    private val ui = ReseamPatches.bundle().ui(activity)

    private val page = WebView(activity).apply {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        addJavascriptInterface(Receiver(), "reseamSignIn")
        webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                if (url.startsWith("$SITE/")) view.evaluateJavascript(LISTENER, null)
            }
        }
        loadUrl("$SITE/login?type=chrome")
    }

    private val dialog = object : Dialog(activity, android.R.style.Theme_DeviceDefault_NoActionBar) {
        @Suppress("OVERRIDE_DEPRECATION")
        override fun onBackPressed() {
            if (page.canGoBack()) page.goBack() else dismiss()
        }
    }

    fun show() {
        dialog.setContentView(content())
        dialog.setOnDismissListener { page.destroy() }
        dialog.window!!.setLayout(MATCH_PARENT, MATCH_PARENT)
        dialog.window!!.setBackgroundDrawable(ColorDrawable(ui.colors.surface))
        dialog.show()
    }

    private fun content() = LinearLayout(ui.context).apply {
        orientation = LinearLayout.VERTICAL
        fitsSystemWindows = true
        addView(ui.topBar(NAME) { dialog.dismiss() }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        addView(page, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
    }

    private inner class Receiver {
        @JavascriptInterface
        fun signedIn(session: String) = postToMainThread {
            if (!dialog.isShowing) return@postToMainThread
            dialog.dismiss()
            onSession(session)
        }
    }

    companion object {
        /** Signs the page out too, which would otherwise sign the same user in again without asking. */
        fun forgetUser() {
            val cookies = CookieManager.getInstance()
            for (url in listOf(SITE, "https://web.pangram.com")) {
                for (cookie in cookies.getCookie(url).orEmpty().split("; ")) {
                    val expired = "${cookie.substringBefore('=')}=; Max-Age=0; Path=/; Secure"
                    cookies.setCookie(url, expired)
                    cookies.setCookie(url, "$expired; Domain=pangram.com")
                }
            }
        }

        private const val LISTENER = """
            window.addEventListener("message", ({ origin, data }) => {
                if (origin === location.origin && data?.type === "CHROME_EXTENSION_MESSAGE" && data.payload?.user?.sessionId)
                    reseamSignIn.signedIn(data.payload.user.sessionId)
            })
        """
    }
}
