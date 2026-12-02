// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.settings.ConversationSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val viewOnceEverywhere = patch(MessengerPatchStrings.viewOnceEverywhere) {
    description(MessengerPatchStrings.viewOnceEverywhereDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Conversations, MessengerStrings.sectionConversations, ConversationSettings.viewOnceEverywhere))

    execute { gate(ConversationSettings.viewOnceEverywhere) { viewOnceShown.after { capture("viewOnce").assign(bool(true)) } } }
}

private val viewOnceProp = method("galleryPluginRender") {
    name("render")
    strings("MultipickerGalleryPluginComponentSpec_Key")
    literals(0x12bL)
}.point { literal(0x12bL) }.next { opcode(Opcode.IPUT_BOOLEAN) }.field()

// Read where the gallery renders, so every host that sets the prop is covered.
private val viewOnceShown = method("galleryRender") {
    accesses { owner(viewOnceProp.owner); name(viewOnceProp.name) }
    paramCount(3)
}.point { field { owner(viewOnceProp.owner); name(viewOnceProp.name) } }.captureAs("viewOnce", Type.Boolean)
