// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.profile

import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.profile.bindings.OldestPosts
import app.reseam.tiktok.profile.bindings.OldestSortMenu
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

val sortProfilesByOldest =
    patch(TikTokPatchStrings.sortProfilesByOldest) {
        description(TikTokPatchStrings.sortProfilesByOldestDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.SearchAndApp,
                TikTokStrings.sectionApp,
                InterfaceSettings.sortProfilesByOldest,
            ),
        )

        execute {
            gate(InterfaceSettings.sortProfilesByOldest) {
                sortMenu.after { OldestSortMenu.addEntry(result) }
                sortChoice.before { param(0).assign(OldestSortMenu.sortValue(param(0))) }
                log.info(
                    "Oldest sort: ${sortMenu.descriptor} lists Oldest, which picks its sort through ${sortChoice.descriptor}."
                )

                profileRequest.before {
                    val page = OldestPosts.page(thisObject, param(1), param(2))
                    whenNotNull(page) { returnValue(page) }
                }
                log.info(
                    "Oldest sort: ${profileRequest.descriptor} loads the posts of the Oldest sort, oldest first."
                )
            }
        }
    }
