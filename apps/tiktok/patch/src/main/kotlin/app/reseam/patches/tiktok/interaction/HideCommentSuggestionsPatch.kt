// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

val hideCommentSuggestions =
    patch(TikTokPatchStrings.hideCommentSuggestions) {
        description(TikTokPatchStrings.hideCommentSuggestionsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionComments,
                InterfaceSettings.hideCommentSuggestions,
            ),
        )

        execute {
            gate(InterfaceSettings.hideCommentSuggestions) {
                stickerRowVisible.before { paramOfType(Type.Boolean).assign(bool(false)) }
                log.info(
                    "Comment suggestions: ${stickerRowVisible.descriptor} always hides the sticker suggestions."
                )

                emojiStripEnabled.alwaysReturn(false)
                log.info(
                    "Comment suggestions: ${emojiStripEnabled.descriptor} returns false: no emoji suggestions."
                )
            }
        }
    }
