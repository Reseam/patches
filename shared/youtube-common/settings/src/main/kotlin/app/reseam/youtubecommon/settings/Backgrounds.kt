// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtubecommon.settings

import app.reseam.patch.settings.Choice

const val CUSTOM_BACKGROUND = "CUSTOM"

fun backgrounds(vararg colors: Choice) =
    listOf(Choice("", YouTubeCommonStrings.backgroundDefault)) + colors + Choice(CUSTOM_BACKGROUND, YouTubeCommonStrings.backgroundCustom)

/** The dark colors every app offers, after its [own]. */
fun darkBackgrounds(vararg own: Choice) =
    backgrounds(
        *own,
        Choice("FF000000", YouTubeCommonStrings.backgroundBlack),
        Choice("FF1C1C1E", YouTubeCommonStrings.backgroundGraphite),
        Choice("FF0A1424", YouTubeCommonStrings.backgroundNavy),
        Choice("FF0B1A14", YouTubeCommonStrings.backgroundForest),
        Choice("FF1A1026", YouTubeCommonStrings.backgroundPlum),
        Choice("FF220E14", YouTubeCommonStrings.backgroundWine),
        Choice("FF1D1611", YouTubeCommonStrings.backgroundCoffee),
    )
