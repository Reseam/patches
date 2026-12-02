// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Motion")

package app.reseam.messenger.display

import android.app.Dialog
import android.content.res.Resources
import android.os.Build
import android.view.WindowManager
import android.view.animation.Animation
import android.view.animation.TranslateAnimation
import app.reseam.messenger.settings.ThemeSettings
import app.reseam.runtime.Export

private const val BLUR_DP = 24f
private const val SLIDE_MS = 250L

@Export
fun show(dialog: Dialog) {
    dialog.show()
    if (!ThemeSettings.blurBehindMenus.value || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val window = dialog.window ?: return
    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
    window.attributes = window.attributes.apply { blurBehindRadius = (BLUR_DP * Resources.getSystem().displayMetrics.density).toInt() }
}

/** A slide from or to the side for the chat screen, where Messenger animates nothing. */
@Export
fun chatAnimation(fragment: Any, enter: Boolean, chatScreen: String): Animation? {
    if (!ThemeSettings.slideChats.value || fragment.javaClass.name != chatScreen) return null
    val (from, to) = if (enter) 1f to 0f else 0f to 1f
    return TranslateAnimation(Animation.RELATIVE_TO_SELF, from, Animation.RELATIVE_TO_SELF, to, Animation.RELATIVE_TO_SELF, 0f, Animation.RELATIVE_TO_SELF, 0f)
        .apply { duration = SLIDE_MS }
}
