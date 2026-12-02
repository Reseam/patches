// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.conversations

import app.reseam.messenger.chat.bindings.Chat
import app.reseam.messenger.chat.bindings.TrackedContacts
import app.reseam.messenger.settings.ChatMenuSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.USER_KEY
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck
import app.reseam.patches.messenger.core.userKeyId
import app.reseam.patches.messenger.inbox.chatMenu

val trackContacts = patch(MessengerPatchStrings.trackContacts) {
    description(MessengerPatchStrings.trackContactsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, chatMenu)
    settings(messengerSettings, section(MessengerSettingsPages.Chats, MessengerStrings.sectionChatMenu, ChatMenuSettings.trackContacts, ChatMenuSettings.showTrackedContacts))

    execute {
        appEntry { Chat.init(application) }
        onAction(ChatMenuSettings.showTrackedContacts) { TrackedContacts.showTracked(activity) }
        presenceCreated.after {
            val user = paramOfType(USER_KEY)
            whenNotNull(user) { TrackedContacts.presence(user.field(userKeyId), paramOfType(Type.Boolean), paramOfType(Type.Long)) }
        }
        typingStates.forEach { it.after { TrackedContacts.typing(param(0), capture("typing")) } }
        TrackedContacts.userIdOf.implement {
            whenNull(param(0)) { returnNull() }
            returnValue(param(0).cast(USER_KEY).field(userKeyId))
        }
    }
}

// Every presence update Messenger gets about someone is built into one of these.
private val presenceCreated = klass("com.facebook.presence.model.PresenceItem").method("<init>") { hasParam(USER_KEY) }

// Both presence managers read a typing broadcast in a static (Intent, manager) handler and turn its state into a
// yes or no with one static (int) check; which manager runs depends on Messenger's config.
private val typingStates = listOf("typingAdHocFetch", "Invalid user id format for typing thread key").map { anchor ->
    method("typing $anchor") { strings(anchor) }
        .point { invokeStatic { params(Type.Int); returns(Type.Boolean) } }
        .next { resultOf() }
        .captureAs("typing")
}
