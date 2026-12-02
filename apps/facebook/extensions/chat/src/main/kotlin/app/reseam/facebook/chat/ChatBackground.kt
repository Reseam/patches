// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ChatBackground")

package app.reseam.facebook.chat

import android.view.View
import app.reseam.bundle.color
import app.reseam.facebook.settings.ChatSettings
import app.reseam.runtime.Export

// The chat theme can repaint the thread after it loads, so the color goes back on with every layout.
@Export
fun apply(root: View) {
    if (ChatSettings.chatBackground.value != "custom") return
    val color = ChatSettings.customChatBackground.color
    root.setBackgroundColor(color)
    root.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ -> view.setBackgroundColor(color) }
}
