// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.media

import app.reseam.messenger.settings.MediaSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val disableStoryAutoAdvance = patch(MessengerPatchStrings.disableStoryAutoAdvance) {
    description(MessengerPatchStrings.disableStoryAutoAdvanceDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Media, MessengerStrings.sectionMedia, MediaSettings.disableStoryAutoAdvance))

    execute { gate(MediaSettings.disableStoryAutoAdvance) { storyFinished.alwaysReturn() } }
}

private val storyFinished = method("storyFinished") { strings("story_playback_finished") }
