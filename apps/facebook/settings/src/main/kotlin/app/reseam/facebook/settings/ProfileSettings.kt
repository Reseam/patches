// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object ProfileSettings : SettingsGroup(FacebookStrings) {
    val hideVerifiedRows by toggle(default = false, icon = Vector.lucide("badge-check"))
    val hideNotes by toggle(default = false, icon = Vector.lucide("message-square-off"))
    val hideGift by toggle(default = false, icon = Vector.lucide("gift"))
    val hideMessageButton by toggle(default = false, icon = Vector.lucide("message-circle-off"))
    val hideAddFriendButton by toggle(default = false, icon = Vector.lucide("user-plus"))
    val hideFollowButton by toggle(default = false, icon = Vector.lucide("user-check"))
    val removedFriends by toggle(default = false, icon = Vector.lucide("user-minus"))
    val friendsCount by text(default = "", icon = Vector.lucide("users"))
    val followersCount by text(default = "", icon = Vector.lucide("user-round-check"))
    val followingCount by text(default = "", icon = Vector.lucide("user-round-plus"))
}
