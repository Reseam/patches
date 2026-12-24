// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.themes

import app.reseam.discord.settings.DiscordStrings

internal val ThemeBase.label: String
    get() = when (this) {
        ThemeBase.DARKER -> DiscordStrings.baseDark
        ThemeBase.MIDNIGHT -> DiscordStrings.baseMidnight
        ThemeBase.LIGHT -> DiscordStrings.baseLight
    }

internal val PaletteFamily.label: String
    get() = when (this) {
        PaletteFamily.NEUTRAL -> DiscordStrings.paletteNeutral
        PaletteFamily.BRAND -> DiscordStrings.paletteBrand
        PaletteFamily.RED -> DiscordStrings.paletteRed
        PaletteFamily.GREEN -> DiscordStrings.paletteGreen
        PaletteFamily.YELLOW -> DiscordStrings.paletteYellow
        PaletteFamily.BLUE -> DiscordStrings.paletteBlue
    }
