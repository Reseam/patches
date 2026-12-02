// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.settings.ConversationSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

// Notes are cut at this many characters by the app itself.
private const val NOTE_LIMIT = 60
private const val LONGER_NOTE_LIMIT = 500

val longerNotes = patch(MessengerPatchStrings.longerNotes) {
    description(MessengerPatchStrings.longerNotesDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Conversations, MessengerStrings.sectionConversations, ConversationSettings.longerNotes))

    execute {
        gate(ConversationSettings.longerNotes) {
            noteLimits.forEach { captureAs("limit", Type.Int).after { capture("limit").assign(int(LONGER_NOTE_LIMIT)) } }
        }
    }
}

// The same limit sizes the counter and the input filter.
private val noteLimits = method("noteLimit") {
    inClass(klass("com.facebook.presence.note.ui.creation.NotesCreationFragment"))
    literals(NOTE_LIMIT.toLong())
}.points { literal(NOTE_LIMIT.toLong()) }
