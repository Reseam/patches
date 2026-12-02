// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.chat.bindings.BoldText
import app.reseam.messenger.chat.bindings.ItalicText
import app.reseam.patch.className
import app.reseam.patch.patch
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER

// Entries of Android's text selection menu, offered wherever you select text you typed.
val boldItalicText = patch(MessengerPatchStrings.boldItalicText) {
    description(MessengerPatchStrings.boldItalicTextDescription)
    compatibleWith(MESSENGER)

    execute {
        mapOf(BoldText.descriptor to "Bold", ItalicText.descriptor to "Italic").forEach { (activity, label) ->
            val name = className(activity)
            manifest.addActivity(name) {
                this["android:label"] = label
                this["android:exported"] = "true"
                this["android:theme"] = "@android:style/Theme.NoDisplay"
            }
            manifest.addIntentFilter(name, "android.intent.action.PROCESS_TEXT", "android.intent.category.DEFAULT", "text/plain")
        }
    }
}
