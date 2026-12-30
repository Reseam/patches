// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("BottomBar")

package app.reseam.youtube.navbuttons

import app.reseam.bundle.appString
import app.reseam.runtime.Export
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.navigation.NavigationBar.NavigationButton
import app.reseam.youtube.settings.AppearanceSettings

private const val BUTTONS = 1

private val chooseAccount = Proto.Writer().message(Endpoints.SIGN_IN) { number(1, 1) }.toByteArray()

private val glass
    get() = AppearanceSettings.bottomBar.value == "GLASS"

/** Whether YouTube gives this account Subscriptions as a button, not as a tab of Home. */
@Volatile
internal var sentWithSubscriptions = true
    private set

@Export fun handlesLongPress(original: Boolean): Boolean = original || AppearanceSettings.longPressYouForAccounts.value

@Export fun useGlass(original: Boolean): Boolean = glass || original

/** Whether the release has icons for tabs in buttons without a label. Older ones crash on such a button. The patch emits this body. */
@Export external fun drawsIconOnlyTabs(): Boolean

/**
 * Whether a page keeps clear of the glass bar. [shortSpace] is what a Short that runs behind the bar keeps clear itself,
 * unless something else is open over it, [openPage].
 */
@Export
fun keepsClear(original: Boolean, shortSpace: Int, openPage: Int): Boolean = original && (shortSpace == 0 || openPage != 0)

/** The bar with its buttons in one format, and Subscriptions among them unless it is a tab. */
@Export
fun arrange(bar: ByteArray): ByteArray {
    val sent = Proto.fields(bar).filter { it.number == BUTTONS }.map { BottomBarButton(checkNotNull(it.bytes)).withAccounts() }
    // The app reads a bar from every section of the guide, and only one has it.
    if (sent.isEmpty()) return bar
    sentWithSubscriptions = sent.haveSubscriptions()
    val (buttons, format) =
        when (AppearanceSettings.homeTabs.value) {
            "NEW" -> sent.filterNot { it.button == NavigationButton.SUBSCRIPTIONS } to if (drawsIconOnlyTabs()) ButtonFormat.ICON_ONLY else ButtonFormat.LABELLED
            "OLD" -> sent.withSubscriptions() to ButtonFormat.LABELLED
            else -> {
                // Without a Home button, nothing leads to a Subscriptions tab in Home.
                val reachable = if (AppearanceSettings.hideHomeButton.value) sent.withSubscriptions() else sent
                reachable to if (sent.any { it.format == ButtonFormat.ICON_ONLY }) ButtonFormat.ICON_ONLY else ButtonFormat.LABELLED
            }
        }
    // The glass bar draws buttons of its own, out of reach of the hook that hides the regular ones.
    val shown = buttons.filterNot { glass && it.button?.isHidden == true }
    return Proto.Writer().apply { shown.forEach { bytes(BUTTONS, it.encodeAs(format)) } }.toByteArray() +
        Proto.replace(bar, mapOf(BUTTONS to null))
}

private fun BottomBarButton.withAccounts() =
    if (button == NavigationButton.LIBRARY && AppearanceSettings.longPressYouForAccounts.value) withLongPress(chooseAccount) else this

private fun List<BottomBarButton>.haveSubscriptions() = any { it.button == NavigationButton.SUBSCRIPTIONS }

private fun List<BottomBarButton>.withSubscriptions(): List<BottomBarButton> {
    if (haveSubscriptions()) return this
    val (others, library) = partition { it.button != NavigationButton.LIBRARY }
    return others + subscriptionsButton(YouTubeContext.applicationContext.appString("subscriptions")) + library
}
