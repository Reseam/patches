// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("VisualMessages")

package app.reseam.instagram.download

import android.content.Context
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import app.reseam.bundle.dpToPx
import app.reseam.instagram.callbacks.ButtonClick
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.runtime.Export

@Export
fun addDownloadButton(viewer: Any, replyRow: ViewGroup, sendButton: View) {
    val context = replyRow.context
    val click = ButtonClick { download(shownMedia(viewer), context) }
    val button = createButton(context, InstagramStrings.downloadLabel, click, context.resources.dpToPx(8))
    button.setColorFilter(Color.WHITE)
    // A tap outside the reply row skips to the next message.
    replyRow.addView(button, replyRow.indexOfChild(sendButton))
}

@Export external fun createButton(context: Context, label: String, click: Any, padding: Int): ImageView

@Export external fun shownMedia(viewer: Any): Any?
