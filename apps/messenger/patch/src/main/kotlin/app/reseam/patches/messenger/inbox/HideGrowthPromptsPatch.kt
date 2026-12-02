// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.inbox

import app.reseam.messenger.settings.ChatsSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.proto
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val hideGrowthPrompts = patch(MessengerPatchStrings.hideGrowthPrompts) {
    description(MessengerPatchStrings.hideGrowthPromptsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, inboxUnits)
    settings(messengerSettings, section(MessengerSettingsPages.Chats, MessengerStrings.sectionChats, ChatsSettings.hideGrowthPrompts))

    execute {
        hideInboxUnit("GROWTH_PROMOTION_UNIT", ChatsSettings.hideGrowthPrompts)
        gate(ChatsSettings.hideGrowthPrompts) {
            activeStatusUpsell.alwaysReturn(false)
            storyCardAllowed.alwaysReturn(false)
            // A suspend function: an immediate result means nothing was shown.
            notesTipSheet.before { returnValue(callStatic("java.lang.Boolean", "valueOf", proto("java.lang.Boolean", Type.Boolean), bool(false))) }
        }
    }
}

// The "Share your own story" card after others' stories: allowed while today's count is under its cap.
private val storyCardShownDate = method("storyCardPrefs") {
    name("<clinit>")
    strings("last_date_creation_card_shown", "creation_card_impression_count")
}.point { string("last_date_creation_card_shown") }.next { opcode(Opcode.SPUT_OBJECT) }.field("storyCardShownDate")

private val storyCardAllowed = method("storyCardAllowed") {
    returns(Type.Boolean)
    accesses { owner(storyCardShownDate.owner); name(storyCardShownDate.name) }
}

// Tip sheets in notes, such as Make my notes public.
private val notesTipSheet = method("notesTipSheet") {
    inClass(klass("com.facebook.presence.note.ui.nux.controller.NotesNuxController"))
    strings("NotesMigNuxBottomSheet")
}

// The "Turn on active status" line at the top of a chat.
private val activeStatusUpsell = method("activeStatusUpsell") {
    strings("an_upsell_thread_header_dismiss_count")
    returns(Type.Boolean)
}
