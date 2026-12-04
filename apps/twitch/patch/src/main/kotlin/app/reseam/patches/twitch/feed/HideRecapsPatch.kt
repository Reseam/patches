// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.twitch.feed

import app.reseam.patch.Type
import app.reseam.patch.function
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.twitch.TwitchPatchStrings
import app.reseam.patches.twitch.core.TWITCH
import app.reseam.patches.twitch.core.TwitchSettingsPages
import app.reseam.patches.twitch.core.resourceId
import app.reseam.patches.twitch.core.twitchSettings
import app.reseam.twitch.settings.FeedSettings
import app.reseam.twitch.settings.TwitchStrings

val hideRecaps = patch(TwitchPatchStrings.hideRecaps) {
    description(TwitchPatchStrings.hideRecapsDescription)
    compatibleWith(TWITCH)
    settings(twitchSettings, section(TwitchSettingsPages.Appearance, TwitchStrings.sectionCategoryAndChannelPages, FeedSettings.hideRecaps))

    execute {
        gate(FeedSettings.hideRecaps) {
            // A disabled shelf also skips its query.
            categoryRecapsShelfEnabled.alwaysReturn(false)
            // The channel list draws its Live now header only under a shelf.
            categoryShelfArm.after { whenEqual(result, string("recaps")) { returnValue(string("control")) } }
            // Channel pages draw their shelf natively, titled Latest Stream Recaps.
            val shelfTitle = resourceId("string", "recaps_shelf_channel_title")
            method("channelRecapsShelf") { literals(shelfTitle) }
                .point {
                    literal(shelfTitle)
                    then(within = 12) { invokeStatic { returns(Type.Void) } }
                }
                .skip()
        }
    }
}

private val categoryRecapsShelfEnabled = function {
    name("useCategoryRecapsShelfEnabled")
    paramCount(1)
}

// Twitch tests category pages with a Recaps shelf, a Clips shelf, or neither, which it calls control.
private val categoryShelfArm = function {
    name("useCategoryShelfArm")
    paramCount(2)
}
