// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.layout

import app.reseam.fonts.settings.FontStrings
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.fonts.customFontFor
import app.reseam.patches.fonts.fontSettings

val customFont = customFontFor(FACEBOOK, facebookSettings, section(FacebookSettingsPages.Appearance, FontStrings.sectionText, *fontSettings))
