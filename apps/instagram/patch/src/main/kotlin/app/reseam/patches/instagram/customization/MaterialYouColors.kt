// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.customization

internal class ThemeColor(val light: String?, val dark: String, vararg val attributes: String)

internal val THEME_COLORS = listOf(
    // Compose screens draw white themselves in the light theme, so backgrounds stay white there.
    ThemeColor(null, "neutral1_900", "primary_background", "cta_banner_background"),
    ThemeColor(null, "neutral1_800", "elevated_background", "elevated_background_intent_card"),
    ThemeColor(
        "neutral1_50", "neutral1_800",
        "secondary_background", "highlight_background", "elevated_highlight_background", "elevated_background_prompt_suggestion",
        "pill_background", "secondary_button_panavision", "prism_chip_background_selected",
    ),
    ThemeColor(
        "neutral2_100", "neutral2_700",
        "secondary_button_background_strong", "secondary_button_elevated_panavision", "inbox_filter_chip_selected_background",
        "separator", "elevated_separator", "stroke", "divider", "prism_chip_background_stroke",
    ),
    // Reels are dark in both themes.
    ThemeColor("neutral1_900", "neutral1_900", "clips_tab_bar_background"),
    ThemeColor("neutral2_700", "neutral2_700", "reels_tab_bar_separator"),
    ThemeColor("neutral1_900", "neutral1_50", "primary_text"),
    ThemeColor("neutral2_600", "neutral2_300", "secondary_text"),
    ThemeColor("accent1_600", "accent1_200", "link", "list_badge"),
    // Instagram writes on these in white in both themes.
    ThemeColor("accent1_600", "accent1_600", "primary_button", "controls"),
    ThemeColor("accent1_100", "accent1_100", "bio_pill_active_background", "pill_active_background", "prism_pill_active_background"),
    ThemeColor("accent1_900", "accent1_900", "bio_pill_active_text", "pill_active_text", "prism_pill_active_text"),
)

private const val COMPOSE_COLORS = "com.instagram.compose.core.theme"

internal val COMPOSE_SHADES = mapOf(
    "$COMPOSE_COLORS.BaseColors" to mapOf(
        "neutral1_50" to listOf("GREY_0"),
        "neutral2_100" to listOf("GREY_1", "GREY_2"),
        "neutral2_200" to listOf("GREY_3"),
        "neutral2_300" to listOf("GREY_4"),
        "neutral2_600" to listOf("GREY_6"),
        "neutral2_700" to listOf("GREY_8"),
        "neutral1_800" to listOf("GREY_9", "GREY_10"),
        "neutral1_900" to listOf("BLACK"),
        "accent1_400" to listOf("BLUE_5"),
    ),
    "$COMPOSE_COLORS.BasePrismColors" to mapOf(
        "neutral1_50" to listOf("GRAY_0", "GRAY_1"),
        "neutral2_100" to listOf("GRAY_2", "GRAY_3"),
        "neutral2_300" to listOf("GRAY_4"),
        "neutral2_600" to listOf("GRAY_6"),
        "neutral2_700" to listOf("GRAY_8", "GRAY_1100"),
        "neutral1_800" to listOf("GRAY_9", "GRAY_10"),
        "neutral1_900" to listOf("BLACK"),
        "accent1_100" to listOf("INDIGO_000", "INDIGO_050"),
        "accent1_200" to listOf("INDIGO_1", "INDIGO_2"),
        "accent1_400" to listOf("BLUE_5"),
        "accent1_600" to listOf("INDIGO_4", "INDIGO_400", "INDIGO_5", "INDIGO_6"),
    ),
    "$COMPOSE_COLORS.BasePrismColorsV2" to mapOf(
        "neutral1_50" to listOf("GRAY_0000", "GRAY_0100", "GRAY_0200", "GRAY_0300"),
        "neutral2_100" to listOf("GRAY_0400", "GRAY_0500"),
        "neutral2_200" to listOf("GRAY_0600"),
        "neutral2_300" to listOf("GRAY_0700"),
        "neutral2_600" to listOf("GRAY_0900", "GRAY_1000"),
        "neutral2_700" to listOf("GRAY_1100", "GRAY_1200", "GRAY_1300"),
        "neutral1_800" to listOf("GRAY_1400", "GRAY_1500"),
        "neutral1_900" to listOf("GRAY_1600", "BLACK"),
        "accent1_100" to listOf("INDIGO_0000", "INDIGO_0100", "INDIGO_0200"),
        "accent1_200" to listOf("INDIGO_0500", "INDIGO_0600", "INDIGO_0700", "INDIGO_0800"),
        "accent1_400" to listOf("BLUE_0900"),
        "accent1_600" to listOf("INDIGO_0900", "INDIGO_1000", "INDIGO_1100", "INDIGO_1200"),
    ),
)
