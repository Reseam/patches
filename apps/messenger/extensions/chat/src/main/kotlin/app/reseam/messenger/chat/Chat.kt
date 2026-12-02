// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Chat")

package app.reseam.messenger.chat

import android.app.Application
import android.content.Context
import app.reseam.runtime.Export

internal lateinit var app: Context

internal val attached get() = ::app.isInitialized

@Export
fun init(application: Application) {
    app = application
}
