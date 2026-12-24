// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.themes

/** The colors [theme] gives Discord's raw palette, by the color Phoenix sends. */
class ThemeColors(theme: ThemeDocument, palette: DiscordPalette) {
    private val byRgb = palette.colors.mapNotNull { raw -> theme.recolored(raw)?.let { (raw.color and RGB) to (it and RGB) } }.toMap()

    // The themed view color, keeping [argb]'s alpha, or null when the theme leaves it.
    fun themed(argb: Long): Long? {
        val color = argb.toInt()
        val rgb = byRgb[color and RGB] ?: return null
        return ((color and RGB.inv()) or rgb).toLong() and 0xFFFFFFFFL
    }
}
