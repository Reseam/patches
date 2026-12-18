// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.accountlocation

import android.content.Context
import android.view.View
import android.widget.TextView
import app.reseam.bundle.dpToPx
import app.reseam.bundle.showToast
import app.reseam.x.settings.TimelineSettings
import app.reseam.x.settings.XStrings

private const val TEXT_SP = 14f
private const val GAP_DP = 4
private const val PIN = "📍"
private const val ASK_ALPHA = 0.5f

/**
 * The flag of the place a post's author is based in, for the post header. A tap names the place. When the
 * community cache doesn't know it, a faded pin asks X on a tap.
 */
internal class LocationView(context: Context) : TextView(context) {
    private var account: Account? = null

    init {
        textSize = TEXT_SP
        setPaddingRelative(resources.dpToPx(GAP_DP), 0, 0, 0)
        visibility = View.GONE
    }

    fun bind(account: Account?) {
        if (account == this.account) return
        this.account = account
        visibility = View.GONE
        load()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        load()
    }

    private fun load() {
        val account = account ?: return
        if (!isAttachedToWindow || !TimelineSettings.showAccountLocation.value) return
        AccountLocations.find(account, { shows(account) }, onKnown = ::show, onUnknown = { offerAsking(account) })
    }

    private fun shows(account: Account) = this.account == account && isAttachedToWindow

    private fun show(location: AccountLocation?) {
        if (location == null) {
            visibility = View.GONE
            return
        }
        val description = if (location.isAccurate) XStrings.accountBasedIn(location.place) else XStrings.accountBasedInUncertain(location.place)
        display(flagOf(location.place), description, alpha = 1f) { context.showToast(description) }
    }

    private fun offerAsking(account: Account) {
        display(PIN, XStrings.accountLocationAsk, ASK_ALPHA) {
            setOnClickListener(null)
            AccountLocations.ask(
                account,
                { shows(account) },
                onKnown = { location ->
                    show(location)
                    if (location == null) context.showToast(XStrings.accountLocationUnknown)
                },
                onFailed = {
                    context.showToast(XStrings.accountLocationUnavailable)
                    offerAsking(account)
                },
            )
        }
    }

    private fun display(text: String, description: String, alpha: Float, onClick: () -> Unit) {
        this.text = text
        this.alpha = alpha
        contentDescription = description
        setOnClickListener { onClick() }
        visibility = View.VISIBLE
    }
}
