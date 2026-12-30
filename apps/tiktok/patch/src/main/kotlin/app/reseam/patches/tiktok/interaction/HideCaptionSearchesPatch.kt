// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.AWEME
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

val hideCaptionSearches =
    patch(TikTokPatchStrings.hideCaptionSearches) {
        description(TikTokPatchStrings.hideCaptionSearchesDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionCaptions,
                InterfaceSettings.hideCaptionSearches,
            ),
        )

        execute {
            gate(InterfaceSettings.hideCaptionSearches) {
                reasonForNoSearches.alwaysReturn(SETTING_OFF)
            }
        }
    }

private const val SETTING_OFF = "SETTING_OFF"

// Null for a post whose caption may have search phrases.
private val reasonForNoSearches =
    method("reasonForNoSearches") {
        strings(SETTING_OFF, "AWEME_NULL")
        params(AWEME)
        returns(Type.String)
    }
