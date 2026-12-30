// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SystemBars")
@file:Suppress("DEPRECATION")

package app.reseam.x.video

import android.app.Application
import android.os.Build
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import app.reseam.bundle.resumedActivity
import app.reseam.bundle.trackResumedActivity
import app.reseam.runtime.Export

private const val HIDDEN_BARS =
    View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY

private var hidden = false

@Export fun initSystemBars(application: Application) = trackResumedActivity(application)

@Export fun hide() = setHidden(true)

@Export
fun show() {
    if (hidden) setHidden(false)
}

private fun setHidden(hide: Boolean) {
    val window = resumedActivity()?.window ?: return
    hidden = hide
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
        val flags = window.decorView.systemUiVisibility
        window.decorView.systemUiVisibility = if (hide) flags or HIDDEN_BARS else flags and HIDDEN_BARS.inv()
        return
    }
    val controller = window.insetsController ?: return
    if (hide) {
        controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsets.Type.systemBars())
    } else {
        controller.show(WindowInsets.Type.systemBars())
    }
}
