// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.inbox

import app.reseam.messenger.settings.ChatsSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

private const val PEOPLE_TAB_FETCH =
    "com.facebook.messaging.peopletab.segments.friendrequests.usecase.PeopleTabPYMKHandler\$fetchPymkSuggestions\$\$inlined\$CoroutineExceptionHandler\$1"

val hideSuggestions = patch(MessengerPatchStrings.hideSuggestions) {
    description(MessengerPatchStrings.hideSuggestionsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, inboxUnits, searchSections)
    settings(
        messengerSettings,
        section(
            MessengerSettingsPages.Chats,
            MessengerStrings.sectionChats,
            ChatsSettings.hidePeopleYouMayKnow,
            ChatsSettings.hideFriendRequestCards,
            ChatsSettings.hideSuggestedInSearch,
            ChatsSettings.hideStrangersInSearch,
        ),
    )

    execute {
        hideInboxUnit("PEOPLE_YOU_MAY_KNOW", ChatsSettings.hidePeopleYouMayKnow)
        hideInboxUnit("PEOPLE_YOU_MAY_KNOW_THREADLIST_END", ChatsSettings.hidePeopleYouMayKnow)
        hideInboxUnit("FRIEND_REQUESTS", ChatsSettings.hideFriendRequestCards)
        hideSearchSection("NULL_STATE_PEOPLE_YOU_MAY_KNOW", ChatsSettings.hidePeopleYouMayKnow)
        hideSearchSection("NULL_STATE_DISCOVER_PEOPLE", ChatsSettings.hidePeopleYouMayKnow)
        hideSearchSection("NULL_STATE_SUGGESTIONS", ChatsSettings.hideSuggestedInSearch)
        hideSearchSection("LOCAL_NON_CONTACT_USERS", ChatsSettings.hideStrangersInSearch)
        hideSearchSection("SERVER_MORE_PEOPLE", ChatsSettings.hideStrangersInSearch)
        gate(ChatsSettings.hidePeopleYouMayKnow) {
            peopleTabFetches.forEach { alwaysReturn() }
            storySuggestions.alwaysReturn()
            notificationsSuggestions.alwaysReturn(false)
        }
    }
}

private val peopleTabFetches = methods("peopleTabFetches") { calls { owner(PEOPLE_TAB_FETCH); name("<init>") } }

private val storySuggestions = method("storySuggestions") {
    strings("MsgrPeopleYouMayKnowQuery")
    returns(Type.Void)
    paramCount(4)
}

// Reads "pymk_jewel_section_hidden" and its server flag; the flag id changes with every release.
private val notificationsSuggestions = method("notificationsSuggestions") { literals(0x101049d00013cf7L) }
