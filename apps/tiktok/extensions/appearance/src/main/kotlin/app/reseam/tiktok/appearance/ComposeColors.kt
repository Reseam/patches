// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ComposeColors")

package app.reseam.tiktok.appearance

import android.app.Application
import app.reseam.runtime.Export

private lateinit var app: Application

@Export
fun init(application: Application) {
    app = application
}

/** The color resource [id] as Compose stores an sRGB color. */
@Export fun fromResource(id: Int): Long = app.getColor(id).toLong() shl 32
