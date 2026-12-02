// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.action
import app.reseam.patch.settings.toggle

object ConversationSettings : SettingsGroup(MessengerStrings) {
    val hideCallButtons by toggle(default = false, icon = Vector.lucide("phone-off"))
    val confirmCalls by toggle(default = false, icon = Vector.lucide("phone-call"))
    val hideAddFriend by toggle(default = false, icon = Vector.lucide("user-plus"))
    val hideCustomize by toggle(default = false, icon = Vector.lucide("palette"))
    val chatBarButtonsInMenu by toggle(default = false, icon = Vector.lucide("square-plus"))
    val keepEmojiSearch by toggle(default = false, icon = Vector.lucide("search"))
    val hideCallGames by toggle(default = false, icon = Vector.lucide("gamepad-2"))
    val hideRecentPhotoCard by toggle(default = false, icon = Vector.lucide("image-off"))
    val disableDisappearingSwipe by toggle(default = true, icon = Vector.lucide("timer-off"))
    val restoreOldEmojiKeyboard by toggle(default = false, icon = Vector.lucide("keyboard"))
    val longerNotes by toggle(default = true, icon = Vector.lucide("sticky-note"))
    val viewOnceEverywhere by toggle(default = false, icon = Vector.lucide("eye"))
    val hideBlockedPictures by toggle(default = false, icon = Vector.lucide("user-round-x"))
    val confirmStrangers by toggle(default = false, icon = Vector.lucide("user-round-check"))
    val customizeMessageActions by toggle(default = false, icon = Vector.lucide("list-ordered"))
    val chooseMessageActions by action(icon = Vector.lucide("arrow-up-down"))
    val hideProfileMenuItems by toggle(default = false, icon = Vector.lucide("user-round-cog"))
    val chooseProfileMenuItems by action(icon = Vector.lucide("list-checks"))
}
