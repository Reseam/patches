// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.display

import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.ThemeSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patch.settings.whenEnabled
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

private const val SYSTEM_EMOJI_SWITCH = "fb.e2e.force_system_emoji_font"

val systemEmoji = patch(MessengerPatchStrings.systemEmoji) {
    description(MessengerPatchStrings.systemEmojiDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Appearance, MessengerStrings.sectionTheme, ThemeSettings.systemEmoji))

    execute { systemEmojiSwitch.after { whenEnabled(ThemeSettings.systemEmoji) { capture("system").assign(bool(true)) } } }
}

// Meta's end-to-end test switch already makes the emoji provider load the phone's emoji font.
private val systemEmojiSwitch = method("emojiTypeface") { strings(SYSTEM_EMOJI_SWITCH) }.point { string(SYSTEM_EMOJI_SWITCH) }.next { resultOf(Type.Boolean) }.captureAs("system")
