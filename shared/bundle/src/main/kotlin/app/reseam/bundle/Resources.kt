// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.bundle

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.util.TypedValue

fun Resources.dpToPx(value: Number, rounded: Boolean = true): Int {
    val pixels = value.toFloat() * displayMetrics.density
    return if (rounded) Math.round(pixels) else pixels.toInt()
}

fun Resources.isNightMode(): Boolean =
    configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

/** The app's own resource [name] of [type], or 0 when the app has none. */
fun Context.identifier(name: String, type: String): Int =
    resources.getIdentifier(name, type, resourcePackage)

/** The app's own text [name], in the user's language. */
fun Context.appString(name: String): String = getString(identifier(name, "string"))

/** The color the app's theme gives its own attribute [name]. */
fun Context.themeColor(name: String): Int =
    TypedValue().also { theme.resolveAttribute(identifier(name, "attr"), it, true) }.data

// A renamed app keeps the package name its resources were compiled under.
private val Context.resourcePackage: String
    get() = applicationInfo.icon.takeIf { it != 0 }?.let(resources::getResourcePackageName) ?: packageName
