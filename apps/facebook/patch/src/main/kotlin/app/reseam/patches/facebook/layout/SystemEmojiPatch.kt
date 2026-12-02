// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.layout

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.InterfaceSettings
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val systemEmoji = patch(FacebookPatchStrings.systemEmoji) {
    description(FacebookPatchStrings.systemEmojiDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Appearance, FacebookStrings.sectionInterface, InterfaceSettings.systemEmoji))

    execute {
        gate(InterfaceSettings.systemEmoji) {
            systemEmojiSwitch.after { capture("forced").assign(bool(true)) }
            emojiPictures.forEach { before { returnNull() } }
        }
    }
}

// Meta's end-to-end test switch makes the provider load the system's color emoji font, and its own fallback
// keeps Facebook's font when that file is missing.
private val systemEmojiSwitch = method("emojiTypeface") {
    strings("%s enabled but system emoji font unavailable at %s; screenshots may flake")
}.point { invokeStatic { owner("com.facebook.endtoend.EndToEnd") } }
    .next { opcode(Opcode.MOVE_RESULT) }
    .captureAs("forced")

// A chat's big emoji is a picture Meta serves at this address. Without one, the chat keeps the emoji drawn in the typeface.
private val emojiPictureAddress = method("emojiPictureAddress") { strings("emoji3") }

private val emojiPictures = methods("emojiPictures") { calls(emojiPictureAddress) }
