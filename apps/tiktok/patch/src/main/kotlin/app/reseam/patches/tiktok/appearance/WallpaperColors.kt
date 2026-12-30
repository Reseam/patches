// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.appearance

import app.reseam.patch.PatchRuntime

// System dynamic colors exist from Android 12.
private const val DYNAMIC_COLORS = "v31"

// Material You's container colors exist from Android 14.
private const val CONTAINER_COLORS = "v34"

/**
 * The [system] color that takes the place of the colors TikTok [ships][shipped], and the closer
 * [container] color where Android has it.
 */
private class WallpaperColor(
    val system: String,
    vararg val shipped: String,
    val container: String? = null,
)

// White text has to stay readable on the accent, and the accent on a dark page, so both themes
// share its middle tone. The transparent accents become solid ones, since a color with both a
// system color and an alpha is a file, which TikTok doesn't read.
private val PALETTE =
    listOf(
        WallpaperColor("system_neutral1_900", "#ff000000", "#ff101010", "#ff121212"),
        WallpaperColor(
            "system_neutral1_800",
            "#ff191919",
            "#ff1b1b1b",
            "#ff1e1e1e",
            container = "system_surface_container_high_dark",
        ),
        WallpaperColor(
            "system_neutral1_800",
            "#ff252525",
            "#ff2c2c2c",
            "#ff2e2e2e",
            container = "system_surface_container_highest_dark",
        ),
        WallpaperColor(
            "system_neutral1_700",
            "#ff343434",
            "#ff383838",
            "#ff3a3a3a",
            "#ff424242",
            "#ff4b4b4b",
            container = "system_surface_bright_dark",
        ),
        WallpaperColor("system_neutral1_10", "#ffffffff"),
        WallpaperColor("system_neutral1_50", "#fff8f8f8"),
        WallpaperColor("system_neutral1_100", "#fff5f5f5", "#fff1f1f1", "#ffeeeeee"),
        WallpaperColor("system_accent1_10", "#0dfe2c55"),
        WallpaperColor("system_accent1_50", "#ffffd9da", "#12fe2c55"),
        WallpaperColor("system_accent1_100", "#2efe2c55"),
        WallpaperColor("system_accent1_200", "#ffff576f", "#4ffe2c55"),
        WallpaperColor("system_accent1_300", "#ffff3b5c"),
        WallpaperColor("system_accent1_500", "#fffe2c55"),
        WallpaperColor("system_accent1_600", "#ffe10543", "#99fe2c55"),
        WallpaperColor("system_accent1_700", "#6efe2c55"),
        WallpaperColor("system_accent1_800", "#45fe2c55"),
        WallpaperColor("system_accent1_900", "#21fe2c55"),
    )

private val WALLPAPER_COLORS =
    PALETTE.flatMap { color -> color.shipped.map { it to color } }.toMap()

internal fun hasWallpaperColor(shipped: String) = shipped in WALLPAPER_COLORS

/** Adds a color that is [shipped] before Android 12 and its wallpaper color after, and names it. */
internal fun PatchRuntime.addWallpaperColor(shipped: String): String {
    val color = WALLPAPER_COLORS.getValue(shipped)
    val name = "reseam_material_you_${shipped.removePrefix("#")}"
    resources.addColor(name, shipped)
    resources.addColor(name, "@android:color/${color.system}", DYNAMIC_COLORS)
    color.container?.let { resources.addColor(name, "@android:color/$it", CONTAINER_COLORS) }
    return name
}
