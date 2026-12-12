// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.core

import app.reseam.patch.function

/** Renders the profile's card that offers Nitro and the Shop. */
internal val profileUpsellCard = function {
    name("children")
    strings("USER_PROFILE_PREMIUM_AND_SHOP_ENTRY_POINTS", "ShopIcon", "NitroWheelIcon")
    paramCount(1)
}
