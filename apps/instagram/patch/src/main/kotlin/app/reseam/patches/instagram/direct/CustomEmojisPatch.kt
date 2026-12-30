// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.direct

import app.reseam.instagram.emoji.bindings.CustomEmojis
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.instagram.settings.InteractionSettings
import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.onChange
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

val customEmojis = patch(InstagramPatchStrings.customEmojis) {
    description(InstagramPatchStrings.customEmojisDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Social, InstagramStrings.sectionSocial, InteractionSettings.emojiFolder))

    execute {
        appEntry { CustomEmojis.load(application) }
        onChange(InteractionSettings.emojiFolder) { CustomEmojis.load(activity) }

        klass(messageText.type).method("<init>").before {
            val text = paramOfType(Type.CharSequence)
            text.assign(CustomEmojis.draw(text))
        }
        composeText.before { capture("text").assign(CustomEmojis.draw(capture("text"))) }
    }
}

// A reply to a profile picture is an ordinary text message with that picture above it.
private val messageText = method("profilePictureReply") {
    name("toString")
    strings("TextReplyToProfilePicReactionXmaViewModel(id=")
}.point { string(", replyContentViewModel=") }
    .next { invokeVirtual { name("append"); params(Type.Object) } }
    .writer(1)
    .field("messageText")

// Newer chats are Compose screens, which lay out every text here.
private val composeText = method("composeText") {
    name("<init>")
    paramCount(6)
    param(3, Type.String)
    param(4, Type.List)
    param(5, Type.List)
    calls { owner("android.text.SpannableString"); name("<init>") }
}.point { opcode(Opcode.IPUT_OBJECT); field { type(Type.CharSequence) } }
    .captureAs("text")
