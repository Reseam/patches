// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.bundle

import android.os.Build
import android.view.View
import android.view.WindowInsets

/** The height of the status bar over this view's window in pixels, or 0 while it isn't shown. */
fun View.statusBarHeight(): Int {
    val insets = rootWindowInsets ?: return 0
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) return insets.getInsets(WindowInsets.Type.statusBars()).top
    @Suppress("DEPRECATION")
    return insets.systemWindowInsetTop
}
