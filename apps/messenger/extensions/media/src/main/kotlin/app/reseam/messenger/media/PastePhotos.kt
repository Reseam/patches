// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PastePhotos")

package app.reseam.messenger.media

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputConnectionWrapper
import android.view.inputmethod.InputContentInfo
import app.reseam.messenger.settings.MediaSettings
import app.reseam.runtime.Export

/** A photo the keyboard pastes opens in Messenger's editor for the chat, like a gallery pick, instead of being sent. */
@Export
fun wrap(connection: InputConnection?): InputConnection? {
    if (connection == null || !MediaSettings.pastePhotos.value) return connection
    return object : InputConnectionWrapper(connection, true) {
        override fun commitContent(content: InputContentInfo, flags: Int, options: Bundle?): Boolean {
            val fragment = composeOpen()
            if (fragment == null || !content.description.hasMimeType("image/*")) return super.commitContent(content, flags, options)
            runCatching { content.requestPermission() }
            deliver(fragment, Intent().setData(content.contentUri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
            return true
        }
    }
}
