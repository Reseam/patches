// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ShortsTab")

package app.reseam.youtube.shorts

import app.reseam.runtime.Export
import app.reseam.youtube.navigation.PageTab
import app.reseam.youtube.navigation.encode
import app.reseam.youtube.settings.ShortsSettings

/** A channel's tabs without Shorts, unless a link opened that tab. */
@Export
fun withoutShortsTab(tabs: Collection<Any>): Collection<Any> {
    if (!ShortsSettings.hideShortsChannel.value) return tabs
    return tabs.filterNot { tab -> PageTab(encode(tab)).run { channelContent == "shorts" && !isSelected } }
}
