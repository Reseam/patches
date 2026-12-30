// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

@file:JvmName("NavigationButtons")

package app.reseam.youtube.navbuttons

import android.os.Build
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import app.reseam.bundle.Logger
import app.reseam.bundle.isNightMode
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.core.debug
import app.reseam.youtube.navigation.NavigationBar.NavigationButton
import app.reseam.youtube.settings.AppearanceSettings

@Export
fun navigationTabCreated(button: NavigationButton?, view: View?) {
    val hidden = button?.isHidden == true
    Logger.debug { "Navigation button created: $button hidden=$hidden" }
    if (hidden) view?.visibility = View.GONE
}

// The notifications tab the server sends in place of Create has no selected icon of its own; the older type's is the same bell, filled.
@Export
fun selectedTabIconType(type: Enum<*>, selected: Boolean): Enum<*> =
    if (selected && type.name == "TAB_ACTIVITY_CAIRO") java.lang.Enum.valueOf(type.declaringJavaClass, "TAB_ACTIVITY") else type

@Export
fun hideNavigationButtonLabels(view: TextView?) {
    val hidden = AppearanceSettings.hideNavigationButtonLabels.value
    Logger.debug { "Navigation button labels hidden=$hidden" }
    if (hidden) view?.visibility = View.GONE
}

@Export
fun useAnimatedNavigationButtons(original: Boolean): Boolean =
    AppearanceSettings.navigationBarAnimations.value.also {
        Logger.debug { "Navigation button animations=$it" }
    }

@Export
fun enableNarrowNavigationButton(original: Boolean): Boolean {
    val narrow = AppearanceSettings.narrowNavigationButtons.value
    val result = narrow || original
    Logger.debug { "Narrow navigation buttons: $original -> $result" }
    return result
}

@Export
fun useTranslucentNavigationStatusBar(original: Boolean): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return original
    val disabled = AppearanceSettings.disableTranslucentStatusBar.value
    val result = !disabled && original
    Logger.debug { "Translucent status bar: $original -> $result" }
    return result
}

@Export
fun useTranslucentNavigationButtons(original: Boolean): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return original
    val darkDisabled = AppearanceSettings.disableTranslucentNavigationBarDark.value
    val lightDisabled = AppearanceSettings.disableTranslucentNavigationBarLight.value
    if (darkDisabled == lightDisabled) return original && !darkDisabled
    val dark = YouTubeContext.applicationContext.resources.isNightMode()
    val disabled = if (dark) darkDisabled else lightDisabled
    val result = original && !disabled
    Logger.debug { "Translucent navigation buttons: $original -> $result" }
    return result
}

@Export
fun hideCreateButton(button: Enum<*>?, menuItem: MenuItem?) = ToolbarButton.CREATE.hide(button, menuItem)

@Export
fun hideNotificationButton(button: Enum<*>?, menuItem: MenuItem?) =
    ToolbarButton.NOTIFICATION.hide(button, menuItem)

@Export
fun hideSearchButton(button: Enum<*>?, menuItem: MenuItem?) = ToolbarButton.SEARCH.hide(button, menuItem)

@Export
fun hideMessagesButton(button: Enum<*>?, menuItem: MenuItem?) = ToolbarButton.MESSAGES.hide(button, menuItem)

private enum class ToolbarButton(
    val kind: String,
    val enabled: () -> Boolean,
    vararg val names: String,
) {
    CREATE(
        "create",
        { AppearanceSettings.hideToolbarCreateButton.value },
        "CREATION_ENTRY",
        "FAB_CAMERA",
    ),
    NOTIFICATION(
        "notification",
        { AppearanceSettings.hideToolbarNotificationButton.value },
        "TAB_ACTIVITY",
        "TAB_ACTIVITY_CAIRO",
    ),
    SEARCH(
        "search",
        { AppearanceSettings.hideToolbarSearchButton.value },
        "SEARCH",
        "SEARCH_CAIRO",
        "SEARCH_BOLD",
    ),
    MESSAGES(
        "messages",
        { AppearanceSettings.hideToolbarMessagesButton.value },
        "MESSAGE_BUBBLE_OVERLAP",
    );

    // Hiding the menu item drops its slot; the menu presenter makes the action view visible again.
    fun hide(button: Enum<*>?, menuItem: MenuItem?) {
        val enabled = enabled()
        val hidden = enabled && button?.name in names
        Logger.debug { "Navigation toolbar $kind: ${button?.name ?: "null"} hidden=$hidden" }
        if (hidden) menuItem?.setVisible(false)
    }
}

internal val NavigationButton.isHidden: Boolean
    get() =
        when (this) {
            NavigationButton.HOME -> AppearanceSettings.hideHomeButton.value
            NavigationButton.SHORTS -> AppearanceSettings.hideShortsButton.value
            NavigationButton.CREATE -> AppearanceSettings.hideCreateButton.value
            NavigationButton.EXPLORE -> false
            NavigationButton.SUBSCRIPTIONS -> AppearanceSettings.hideSubscriptionsButton.value
            NavigationButton.NOTIFICATIONS -> AppearanceSettings.hideNotificationsButton.value
            NavigationButton.LIBRARY -> AppearanceSettings.hideLibraryButton.value
        }
