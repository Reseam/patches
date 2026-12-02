// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ThemeColors")

package app.reseam.facebook.ui

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import app.reseam.bundle.color
import app.reseam.facebook.settings.ThemeSettings
import app.reseam.runtime.Export
import java.util.concurrent.ConcurrentHashMap

private val backgrounds = setOf(
    "WASH", "WEB_WASH", "SURFACE_BACKGROUND", "CARD_BACKGROUND", "CARD_BACKGROUND_FLAT", "NAV_BAR_BACKGROUND",
    "TAB_BAR_BACKGROUND", "POPOVER_BACKGROUND", "COMMENT_BACKGROUND", "LIST_CELL_BACKGROUND", "TEXT_INPUT_BAR_BACKGROUND",
    "BACKGROUND_DEEMPHASIZED",
)
private val accents = setOf("ACCENT", "BLUE_LINK", "PRIMARY_BUTTON_BACKGROUND", "TAB_BAR_ACTIVE_ICON")
private val accentGroups = listOf("TOGGLE_ACTIVE_", "SWITCH_CHECKED_", "PROGRESS_RING_BLUE_")
private val badges = setOf("NOTIFICATION_BADGE", "BLUE_BADGE", "DOT_BADGE_BLUE")
private const val LOGO = "FB_WORDMARK"
private const val DARK_LUMINANCE = 0.2f

private fun isDark(context: Context) =
    context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

private fun accent(context: Context): Int? = when (ThemeSettings.accentColor.value) {
    "material_you" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getColor(if (isDark(context)) android.R.color.system_accent1_200 else android.R.color.system_accent1_600)
    } else {
        null
    }
    "custom" -> ThemeSettings.customAccentColor.color
    else -> null
}

// Background tokens only turn black when Facebook already resolved them dark, so light mode keeps its colors.
@Export
fun color(token: Enum<*>, color: Int, context: Context): Int {
    val name = token.name
    return when {
        name in backgrounds || name.startsWith("BOTTOM_SHEET_") ->
            if (ThemeSettings.amoled.value && Color.luminance(color) < DARK_LUMINANCE) Color.BLACK else color
        name in accents || accentGroups.any { name.startsWith(it) } -> accent(context) ?: color
        name in badges -> if (ThemeSettings.badgeColor.value == "custom") ThemeSettings.customBadgeColor.color else color
        name == LOGO -> if (ThemeSettings.logoColor.value == "custom") ThemeSettings.customLogoColor.color else color
        else -> color
    }
}

private val resourceTokens = ConcurrentHashMap<Int, Enum<*>>()

// A token's color can also leave as a color resource id that Litho resolves later, so the id remembers its token.
@Export
fun resource(token: Enum<*>, id: Int): Int = id.also { resourceTokens[it] = token }

@Export
fun resourceColor(id: Int, color: Int, context: Context): Int = resourceTokens[id]?.let { color(it, color, context) } ?: color
