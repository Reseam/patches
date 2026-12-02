// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.notifications

import app.reseam.messenger.notifications.bindings.Notifications
import app.reseam.messenger.notifications.bindings.Sounds
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.NotificationSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.redirectTo
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val customSounds = patch(MessengerPatchStrings.customSounds) {
    description(MessengerPatchStrings.customSoundsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Notifications, MessengerStrings.sectionNotifications, NotificationSettings.soundsFolder))

    execute {
        appEntry { Notifications.init(application) }
        // Raw resource names are stripped, so the role is learned from the name each sound is registered under.
        soundRegistry.after {
            whenInstanceOf(result, rawSoundInit.owner) { Sounds.registered(param(0), result.cast(rawSoundInit.owner).field(rawSoundResource)) }
        }
        soundFile.redirectTo(Sounds.open)
    }
}

private val soundRegistry = method("soundRegistry") { strings("Unable to make descriptor! (%s)", "send", "sent", "in_app_notification") }

private val rawSoundInit = soundRegistry.point { invokeDirect { name("<init>"); params(Type.Int, Type.Float, Type.Int) } }.callee("rawSoundInit")

// The first value the constructor stores is the raw resource id.
private val rawSoundResource = rawSoundInit.point { opcode(Opcode.IPUT) }.field("rawSoundResource")

private val soundFile = method("soundPlayer") {
    calls { owner("android.content.res.Resources"); name("openRawResourceFd") }
    calls { owner("android.media.MediaPlayer"); name("setDataSource") }
    returns(Type.Boolean)
}.point { invokeVirtual { owner("android.content.res.Resources"); name("openRawResourceFd") } }
