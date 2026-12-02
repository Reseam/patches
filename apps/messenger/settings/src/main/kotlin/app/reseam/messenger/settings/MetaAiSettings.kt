// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object MetaAiSettings : SettingsGroup(MessengerStrings) {
    val hideMetaAi by toggle(default = true, icon = Vector.lucide("bot-off"))
    val hideAiStickerTools by toggle(default = true, icon = Vector.lucide("wand-sparkles"))
    val hideAvatarStickers by toggle(default = false, icon = Vector.lucide("sticker"))
    val blockMetaAiChats by toggle(default = false, icon = Vector.lucide("message-circle-x"))
}
