// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("InstantDownloader")

package app.reseam.instagram.download

import android.view.View
import app.reseam.instagram.instants.InstantsButton
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.runtime.Export

private val button = InstantsButton<Any> { media, onCamera ->
    visibility = if (onCamera || media == null) View.GONE else View.VISIBLE
}

@Export
fun attach(viewer: Any, root: View, page: Enum<*>) =
    button.attach(viewer, root, page) {
        text = InstagramStrings.downloadLabel
        contentDescription = InstagramStrings.downloadInstantDescription
        setOnClickListener { button.content?.let { download(it, context) } }
    }

@Export
fun showItem(item: Any?) {
    button.content = media(item)
}

@Export fun showPage(page: Enum<*>) = button.showPage(page)

@Export fun detach(viewer: Any?) = button.detach(viewer)
