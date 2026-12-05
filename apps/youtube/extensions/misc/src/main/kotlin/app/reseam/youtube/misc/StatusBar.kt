// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("StatusBar")
@file:Suppress("DEPRECATION")

package app.reseam.youtube.misc

import android.app.Activity
import android.app.Dialog
import android.view.View
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import app.reseam.runtime.Export
import app.reseam.youtube.settings.AppearanceSettings

private val hidden
    get() = AppearanceSettings.hideStatusBar.value

@Export
fun hide(activity: Activity) = hide(activity.window)

@Export
fun hideInDialog(dialog: Dialog) = hide(checkNotNull(dialog.window))

private fun hide(window: Window) {
    if (hidden) window.decorView.systemUiVisibility = window.decorView.systemUiVisibility or View.SYSTEM_UI_FLAG_FULLSCREEN
}

/** YouTube resets the system bars as it enters and leaves fullscreen; the status bar stays hidden. */
@Export
fun setSystemUiVisibility(view: View, flags: Int) {
    view.systemUiVisibility = if (hidden) flags or View.SYSTEM_UI_FLAG_FULLSCREEN else flags
}

@Export
fun show(controller: WindowInsetsController, types: Int) {
    controller.show(if (hidden) types and WindowInsets.Type.statusBars().inv() else types)
}
