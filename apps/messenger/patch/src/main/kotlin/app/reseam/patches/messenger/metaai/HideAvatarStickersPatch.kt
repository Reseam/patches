// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.metaai

import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.MetaAiSettings
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.pluginGates
import app.reseam.patches.messenger.core.signatureCheck

val hideAvatarStickers = patch(MessengerPatchStrings.hideAvatarStickers) {
    description(MessengerPatchStrings.hideAvatarStickersDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.MetaAi, MessengerStrings.sectionMetaAi, MetaAiSettings.hideAvatarStickers))

    execute {
        gate(MetaAiSettings.hideAvatarStickers) {
            pluginGates("com.facebook.stickers.keyboardls.avatartab.plugins.core.tabs.AvatarTabImplementation").forEach { alwaysReturn(false) }
        }
    }
}
