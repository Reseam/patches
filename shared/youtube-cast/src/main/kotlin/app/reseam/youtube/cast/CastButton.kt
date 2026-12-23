// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("CastButton")

package app.reseam.youtube.cast

import android.view.View
import app.reseam.bundle.findActivity
import app.reseam.runtime.Export
import app.reseam.youtubecast.settings.CastSettings
import java.util.Collections
import java.util.WeakHashMap

// androidx's values for a cast button without a connection and with one.
private const val DISCONNECTED = 0
private const val CONNECTED = 2

internal var appCasts = false
    private set

private val buttons = Collections.newSetFromMap(WeakHashMap<View, Boolean>())
private val entryPointStates = WeakHashMap<View, Enum<*>>()
private var appConnection = DISCONNECTED
private var opensAppCasting = false

@Export
fun castEnabled(enabled: Boolean): Boolean {
    appCasts = enabled
    return enabled || CastSettings.castWithoutAds.value
}

@Export fun deviceFound(found: Boolean): Boolean = found || CastSettings.castWithoutAds.value

@Export
fun onDraw(button: View) {
    buttons += button
}

@Export
fun connection(state: Int): Int {
    appConnection = state
    return if (Casting.device != null) CONNECTED else state
}

// The patch emits this body.
@Export external fun setEntryPointState(button: View, state: Any)

/** Draws a new [button] with the look of our connection, before the app tells it a state. */
@Export
fun addEntryPoint(button: View, state: Enum<*>?) {
    if (state != null) setEntryPointState(button, state)
}

/** The state to draw the entry point button in, one of the app's own. */
@Export
fun entryPointState(button: View, state: Enum<*>): Any {
    entryPointStates[button] = state
    appConnection = if (state.name in setOf("CONNECTING", "CONNECTED")) CONNECTED else DISCONNECTED
    return if (Casting.device != null) checkNotNull(state.declaringJavaClass.enumConstants).first { it.name == "CONNECTED" } else state
}

internal fun showConnection() {
    buttons.toList().forEach(View::refreshDrawableState)
    entryPointStates.toList().forEach { (button, state) -> setEntryPointState(button, state) }
}

/** Opens the devices without ads, unless the app casts by itself or is asked to. */
@Export
fun open(button: View): Boolean {
    if (opensAppCasting || appConnection != DISCONNECTED || !CastSettings.castWithoutAds.value) return false
    val activity = button.context.findActivity() ?: return false
    CastSheet(activity) { openAppCasting(button) }.show()
    return true
}

/** The click listener for the cast button that is no MediaRouteButton. */
@Export
fun onClick(original: View.OnClickListener?): View.OnClickListener = View.OnClickListener { button ->
    if (!open(button)) original?.onClick(button)
}

private fun openAppCasting(button: View) {
    Casting.stop()
    opensAppCasting = true
    button.performClick()
    opensAppCasting = false
}
