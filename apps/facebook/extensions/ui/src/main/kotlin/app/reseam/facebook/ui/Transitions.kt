// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Transitions")

package app.reseam.facebook.ui

import android.view.ViewPropertyAnimator
import app.reseam.facebook.settings.InterfaceSettings
import app.reseam.runtime.Export

private fun disabled() = InterfaceSettings.disableTransitions.value

@Export
fun animation(resource: Int): Int = if (disabled()) 0 else resource

@Export
fun animate(animate: Boolean): Boolean = animate && !disabled()

@Export
fun setDuration(animator: ViewPropertyAnimator, duration: Long): ViewPropertyAnimator =
    animator.setDuration(if (disabled()) 0 else duration)
