// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ThemeColors")

package app.reseam.youtube.colors

import android.app.Application
import android.content.Context
import android.graphics.Color
import android.os.Build
import app.reseam.bundle.Logger
import app.reseam.bundle.identifier
import app.reseam.runtime.ColorValue
import app.reseam.runtime.Export
import java.io.IOException

private const val OPAQUE = 0xFF000000.toInt()
private const val SECONDARY_TEXT_ALPHA = 0xB3

@Export fun canReplaceColors(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

@Export fun hasWallpaperColors(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** False while the app has the colors it was patched with. */
@Volatile
var areColorsReplaced = false
    private set

/** What the user picked, or null for the app's own color. */
val ColorValue.chosen: Int?
    get() = value.takeIf { it != default }

fun applyColors(application: Application, colors: Map<Int, TableColor>) {
    if (!canReplaceColors() || colors.isEmpty()) return
    try {
        replaceColors(application, colors)
        areColorsReplaced = true
    } catch (refused: IOException) {
        Logger.warn(refused) { "The app keeps the colors it was patched with" }
    }
}

/** [color] for each resource the patch put on [list]. It lists names, because an array of colors would lead on to the colors they refer to. */
fun listedColors(context: Context, list: String, color: TableColor?): Map<Int, TableColor> {
    if (color == null) return emptyMap()
    return context.resources.getStringArray(context.identifier("reseam_theme_$list", "array")).associate { context.identifier(it, "color") to color }
}

fun textColors(context: Context, theme: String, color: Int?): Map<Int, TableColor> =
    listedColors(context, "${theme}_text", color?.let(TableColor::argb)) +
        listedColors(context, "${theme}_secondary_text", color?.let { TableColor.argb(secondaryText(it)) })

fun playerButtonColors(context: Context, color: Int?): Map<Int, TableColor> = listedColors(context, "player_buttons", color?.let(TableColor::argb))

fun secondaryText(color: Int): Int = color.withAlpha(SECONDARY_TEXT_ALPHA)

/** A fade into a page, with [backgroundFor] a solid color in place of its stops. One without a solid stop is a shade over a picture. */
fun recolorFade(stops: IntArray, backgroundFor: (Int) -> Int?): IntArray =
    if (stops.none { it.isSolid }) stops
    else IntArray(stops.size) { index -> stops[index].let { stop -> backgroundFor(stop.solid)?.withAlpha(Color.alpha(stop)) ?: stop } }

val Int.solid: Int
    get() = this or OPAQUE

fun Int.withAlpha(alpha: Int): Int = Color.argb(alpha, Color.red(this), Color.green(this), Color.blue(this))

private val Int.isSolid: Boolean
    get() = this == solid
