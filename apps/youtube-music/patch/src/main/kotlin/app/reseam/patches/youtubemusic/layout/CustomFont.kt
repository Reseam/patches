// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.layout

import app.reseam.fonts.settings.FontStrings
import app.reseam.patch.settings.section
import app.reseam.patches.fonts.customFontFor
import app.reseam.patches.fonts.fontSettings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings

val customFont = customFontFor(YOUTUBE_MUSIC, youTubeMusicSettings, section(YouTubeMusicSettingsPages.Interface, FontStrings.sectionText, *fontSettings))
