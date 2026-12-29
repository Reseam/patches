// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("MaterialYou")

package app.reseam.instagram.theme

import android.content.Context
import android.graphics.Color
import android.os.Build
import app.reseam.bundle.identifier
import app.reseam.runtime.Export
import java.util.concurrent.ConcurrentHashMap

private lateinit var app: Context
private val styles = ConcurrentHashMap<Int, Int>()

@Export fun hasSystemColors(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Export
fun init(context: Context) {
    app = context
}

@Export
fun overlay(activity: Context, style: String) {
    if (hasSystemColors()) activity.theme.applyStyle(activity.identifier(style, "style"), true)
}

@Export
fun style(style: Int): Int {
    if (!hasSystemColors()) return style
    return styles.getOrPut(style) {
        app.identifier("Reseam${app.resources.getResourceEntryName(style)}", "style").takeIf { it != 0 } ?: style
    }
}

@Export
fun composeColor(systemColor: String, original: Long): Long {
    if (!hasSystemColors()) return original
    return Color.pack(app.getColor(app.resources.getIdentifier(systemColor, "color", "android")))
}
