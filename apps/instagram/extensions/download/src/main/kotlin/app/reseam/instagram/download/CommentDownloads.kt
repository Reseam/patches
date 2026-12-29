// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("CommentDownloads")

package app.reseam.instagram.download

import android.app.Application
import app.reseam.instagram.callbacks.ButtonClick
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.runtime.Export

private lateinit var app: Application

@Export
fun init(application: Application) {
    app = application
}

@Export fun hasMedia(comment: Any): Boolean = photo(comment) != null || gifUrl(comment) != null

@Export
fun downloadClick(comment: Any): Any = ButtonClick { download(comment) }

private fun download(comment: Any) {
    val source = photo(comment)?.let(::bestMediaUrl) ?: gifUrl(comment)?.let { MediaUrl(it, MediaType.GIF) }
    val started = source != null && enqueue(app, author(comment), source, 0)
    showToast(app, if (started) InstagramStrings.downloadStarted else InstagramStrings.downloadMediaUrlMissing)
}
