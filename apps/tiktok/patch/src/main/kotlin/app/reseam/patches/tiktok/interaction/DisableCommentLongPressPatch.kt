// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

val disableCommentLongPress =
    patch(TikTokPatchStrings.disableCommentLongPress) {
        description(TikTokPatchStrings.disableCommentLongPressDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionOverlay,
                InterfaceSettings.disableCommentLongPress,
            ),
        )

        execute {
            gate(InterfaceSettings.disableCommentLongPress) {
                commentLongPress.alwaysReturn()
                commentLongClick.alwaysReturn(false)
                // Like the Like button's, so holding Comments reaches the video's 2x speed.
                commentLongPressArea.alwaysReturn(false)
                log.info(
                    "Comment long press: ${commentLongPressArea.descriptor} returns false: holding Comments passes to the video."
                )
            }
        }
    }
