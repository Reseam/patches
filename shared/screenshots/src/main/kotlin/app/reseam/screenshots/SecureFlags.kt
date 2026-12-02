// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SecureFlags")

package app.reseam.screenshots

import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import android.view.ViewManager
import android.view.Window
import android.view.WindowManager
import app.reseam.bundle.ReseamPatches
import app.reseam.runtime.Export
import app.reseam.runtime.ToggleValue

private var setting: ToggleValue? = null

@Export
fun gateOn(toggleKey: String, toggleDefault: Boolean) {
    setting = ToggleValue(ReseamPatches.NAME, toggleKey, toggleDefault)
}

@Export
fun addFlags(window: Window, flags: Int) = window.addFlags(cleared(flags))

@Export
fun setFlags(window: Window, flags: Int, mask: Int) = window.setFlags(cleared(flags), mask)

@Export
fun setAttributes(window: Window, params: WindowManager.LayoutParams?) {
    window.attributes = cleared(params)
}

@Export(name = "addWindow")
fun addView(manager: WindowManager, view: View, params: ViewGroup.LayoutParams?) =
    manager.addView(view, cleared(params))

@Export(name = "updateWindow")
fun updateViewLayout(manager: WindowManager, view: View, params: ViewGroup.LayoutParams?) =
    manager.updateViewLayout(view, cleared(params))

@Export
fun addView(manager: ViewManager, view: View, params: ViewGroup.LayoutParams?) =
    manager.addView(view, cleared(params))

@Export
fun updateViewLayout(manager: ViewManager, view: View, params: ViewGroup.LayoutParams?) =
    manager.updateViewLayout(view, cleared(params))

@Export fun setSecure(view: SurfaceView, secure: Boolean) = view.setSecure(secure && !allowed())

private fun allowed() = setting?.value != false

private fun cleared(flags: Int) = if (allowed()) flags and WindowManager.LayoutParams.FLAG_SECURE.inv() else flags

private fun <T : ViewGroup.LayoutParams> cleared(params: T?): T? = params.also {
    if (it is WindowManager.LayoutParams) it.flags = cleared(it.flags)
}
