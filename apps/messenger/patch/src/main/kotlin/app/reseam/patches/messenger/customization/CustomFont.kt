// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.customization

import app.reseam.fonts.settings.FontStrings
import app.reseam.patch.settings.section
import app.reseam.patches.fonts.customFontFor
import app.reseam.patches.fonts.fontSettings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings

val customFont = customFontFor(MESSENGER, messengerSettings, section(MessengerSettingsPages.Appearance, FontStrings.sectionText, *fontSettings))
