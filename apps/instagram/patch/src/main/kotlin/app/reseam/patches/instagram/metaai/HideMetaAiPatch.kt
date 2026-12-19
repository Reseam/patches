// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.metaai

import app.reseam.instagram.settings.MetaAiSettings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

val hideMetaAi = patch(InstagramPatchStrings.hideMetaAi) {
    description(InstagramPatchStrings.hideMetaAiDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(
        instagramSettings,
        section(InstagramSettingsPages.MetaAi, MetaAiSettings.hideInExploreSearch, MetaAiSettings.hideInDirect, MetaAiSettings.hideInPosts),
    )

    execute {
        hideMetaAiInExplore()
        hideMetaAiInDirect()
        hideMetaAiInPosts()
    }
}
