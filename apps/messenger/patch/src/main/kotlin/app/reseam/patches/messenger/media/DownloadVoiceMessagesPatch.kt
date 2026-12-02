// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.media

import app.reseam.messenger.media.bindings.VoiceMessages
import app.reseam.messenger.settings.MediaSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val downloadVoiceMessages = patch(MessengerPatchStrings.downloadVoiceMessages) {
    description(MessengerPatchStrings.downloadVoiceMessagesDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Media, MessengerStrings.sectionMedia, MediaSettings.saveVoiceMessages))

    execute {
        appEntry { VoiceMessages.init(application) }
        // Returns the cached file, downloading it first when needed, whenever a voice message plays.
        voiceMessageFile.after { VoiceMessages.played(result) }
    }
}

private val voiceMessageFile = method("voiceMessageFile") { strings("ignored_request_due_to_cache_failure") }
