// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.core

import app.reseam.discord.bindings.MenuItems
import app.reseam.patch.before
import app.reseam.patch.function
import app.reseam.patch.patch

/** Renders the long-press menu on a message from its groups of rows. */
internal val messageMenu = function {
    name("render")
    strings("shouldShowEmojiRow", "AnalyticsLocationProvider")
    paramCount(1)
}

/** Keeps the message whose menu is rendering, for patches that add rows to it with `MenuItems.shownSheet`. */
internal val messageMenuSheet = patch {
    compatibleWith(DISCORD)
    dependsOn(discordModules)

    execute {
        longPressMessageActionSheet.before { MenuItems.LongPressMessageActionSheet(param(0)) }
    }
}

private val longPressMessageActionSheet = function {
    name("LongPressMessageActionSheet")
    strings("MESSAGE_LONG_PRESS_MENU", "actionSheetSource")
    paramCount(1)
}
