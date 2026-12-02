// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ProfileCounts")

package app.reseam.facebook.profile

import app.reseam.facebook.settings.ProfileSettings
import app.reseam.runtime.Export

private val count = Regex("^[\\d.,]+[KkMm]? (friends?|followers?|following)$")

@Volatile private var ownProfileShown = false

@Export
fun shown(relationship: Enum<*>?) {
    ownProfileShown = relationship?.name == "SELF"
}

@Export
fun left() {
    ownProfileShown = false
}

@Export
fun text(text: String?): String? {
    if (!ownProfileShown || text == null) return text
    val word = count.matchEntire(text)?.groupValues?.get(1) ?: return text
    val custom = when {
        word.startsWith("friend") -> ProfileSettings.friendsCount.value
        word.startsWith("follower") -> ProfileSettings.followersCount.value
        else -> ProfileSettings.followingCount.value
    }.trim()
    return if (custom.isEmpty()) text else "$custom $word"
}
