// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.badgevault.BadgeVault
import app.reseam.discord.phoenix.bridge.application
import app.reseam.discord.phoenix.discord.ProfileBadge
import app.reseam.discord.phoenix.rest.GetUserProfile
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.uri

// Phoenix builds a badge's image address from its icon name alone.
private val BADGE_ICON = Regex("/badge-icons/([^/]+)\\.png")

internal object VaultBadges {
    init {
        BadgeVault.load(application)
        Rest.onResponse(GetUserProfile) { profile ->
            val added = BadgeVault.of(profile.body.user.id).map { badge ->
                ProfileBadge().apply {
                    id = badge.id
                    description = badge.name
                    icon = badge.id
                }
            }
            if (added.isNotEmpty()) profile.body.badges = (profile.body.badges + added).toMutableList()
        }
        Views.edit(IMAGE) {
            val icon = uri?.let(BADGE_ICON::find)?.groupValues?.get(1) ?: return@edit
            BadgeVault.image(icon)?.let { uri = it }
        }
    }
}
