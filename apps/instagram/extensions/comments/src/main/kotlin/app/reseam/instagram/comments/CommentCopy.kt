// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("CommentCopy")

package app.reseam.instagram.comments

import android.app.Application
import app.reseam.bundle.copyToClipboard
import app.reseam.instagram.callbacks.ButtonClick
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.runtime.Export

private lateinit var app: Application

@Export
fun init(application: Application) {
    app = application
}

@Export
fun click(text: String?): Any = ButtonClick { app.copyToClipboard(text.orEmpty(), InstagramStrings.commentCopied) }
