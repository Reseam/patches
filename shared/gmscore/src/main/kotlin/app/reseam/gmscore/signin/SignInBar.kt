// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.accounts.AccountManager
import android.annotation.SuppressLint
import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import android.widget.LinearLayout
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.identifier
import app.reseam.gmscore.restartApp
import app.reseam.gmscore.settings.GmsCoreStrings
import app.reseam.gmscore.usesGmsCore
import app.reseam.runtime.ui.Ui

private const val MARGIN_DP = 8f
private const val TABS = "pivot_bar"

/** The minimized players of YouTube Music and YouTube. */
private val SMALL_PLAYERS = listOf("mini_player", "floaty_bar_controls_view")

/**
 * Keeps a way to sign in over [main] for as long as the app has no working Google login. The app itself only
 * shows that it can't connect.
 */
internal fun showSignInBar(main: Activity) = main.application.registerActivityLifecycleCallbacks(
    object : Application.ActivityLifecycleCallbacks {
        private var bar: SignInBar? = null

        override fun onActivityResumed(activity: Activity) {
            if (activity !== main) return
            val next = barFor(main)
            // The app only picks up a new account, and what failed to load without one, when it starts.
            if (bar != null && next == null) return main.restartApp()
            bar?.let { (it.parent as ViewGroup).removeView(it) }
            bar = next?.also { main.addContentView(it, it.params()) }
        }

        override fun onActivityDestroyed(activity: Activity) {
            if (activity === main) main.application.unregisterActivityLifecycleCallbacks(this)
        }

        override fun onActivityCreated(activity: Activity, state: Bundle?) {}

        override fun onActivityStarted(activity: Activity) {}

        override fun onActivityPaused(activity: Activity) {}

        override fun onActivityStopped(activity: Activity) {}

        override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}
    },
)

private fun barFor(main: Activity): SignInBar? {
    if (usesGmsCore()) return null
    val ui = ReseamPatches.bundle().ui(main)
    return when {
        isSignedOut(main) -> SignInBar(ui, GmsCoreStrings.signedOut, GmsCoreStrings.signInAgainSignIn) {
            addAccount(AccountManager.get(main), ACCOUNT_TYPE, null, null, null, main, null, null)
        }
        keyringBlocked || keyringOffline != null -> SignInBar(
            ui,
            GmsCoreStrings.keyringBlockedTitle,
            if (main.canExemptKeyring()) GmsCoreStrings.keyringBlockedAllow else GmsCoreStrings.keyringBlockedOpenSettings,
        ) {
            main.startActivity(Intent(main, KeyringBlockedActivity::class.java))
        }
        else -> null
    }
}

/** Stays above the app's tabs and small player, and hides when a full player or another screen covers the tabs. */
@SuppressLint("ViewConstructor")
private class SignInBar(private val ui: Ui, message: String, action: String, onAction: () -> Unit) :
    LinearLayout(ui.context), ViewTreeObserver.OnGlobalLayoutListener, ViewTreeObserver.OnPreDrawListener {
    private var tabs: View? = null
    private var smallPlayers = emptyList<View>()

    init {
        gravity = Gravity.CENTER_VERTICAL
        background = ui.shape(ui.colors.secondaryContainer, 16f)
        elevation = ui.px(6f).toFloat()
        setPadding(ui.px(16f), ui.px(8f), ui.px(8f), ui.px(8f))
        addView(ui.text(message, ui.type.bodyMedium, ui.colors.onSecondaryContainer), LayoutParams(0, WRAP_CONTENT, 1f))
        addView(ui.button(action) { onAction() })
        visibility = INVISIBLE
    }

    fun params() = FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { setMargins(ui.px(MARGIN_DP), 0, ui.px(MARGIN_DP), 0) }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnGlobalLayoutListener(this)
        viewTreeObserver.addOnPreDrawListener(this)
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnGlobalLayoutListener(this)
        viewTreeObserver.removeOnPreDrawListener(this)
        super.onDetachedFromWindow()
    }

    override fun onGlobalLayout() {
        tabs = find(TABS)
        smallPlayers = SMALL_PLAYERS.mapNotNull(::find)
    }

    override fun onPreDraw(): Boolean {
        val screen = rootView.height
        val tabsTop = tabs?.takeIf(View::isShown)?.top() ?: screen
        val top = smallPlayers.filter(View::isShown).minOfOrNull { it.top() }?.coerceAtMost(tabsTop) ?: tabsTop
        // A player opening to full screen takes its top edge up with it.
        val shown = tabsTop < screen && top > screen / 2
        visibility = if (shown) VISIBLE else INVISIBLE
        if (shown) y = (top - (parent as View).top() - height - ui.px(MARGIN_DP)).toFloat()
        return true
    }

    private fun find(name: String): View? = rootView.findViewById(context.identifier(name, "id"))

    private fun View.top(): Int = IntArray(2).also(::getLocationInWindow)[1]
}
