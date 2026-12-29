// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("MediaLinks")

package app.reseam.instagram.download

import android.content.Context
import android.view.View
import app.reseam.bundle.copyToClipboard
import app.reseam.bundle.showToast
import app.reseam.instagram.refs.children
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.runtime.Export

@Export fun copyLinkLabel(): String = InstagramStrings.copyMediaLink

@Export
fun copyLinkClick(media: Any?, currentIndex: Int, context: Context): View.OnClickListener =
    View.OnClickListener { copyLink(media, currentIndex, context) }

@Export
fun copyLink(media: Any?, currentIndex: Int, context: Context) {
    val shown = media?.let(::children)?.getOrNull(currentIndex) ?: media
    val link = shown?.let(::bestMediaUrl)?.url
    if (link == null) context.showToast(InstagramStrings.mediaLinkMissing)
    else context.copyToClipboard(link, InstagramStrings.mediaLinkCopied)
}
