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

private const val COMMENT_SURPRISE = "com.ss.android.ugc.aweme.comment.model.CommentSurprise"

val hideCommentAnimations =
    patch(TikTokPatchStrings.hideCommentAnimations) {
        description(TikTokPatchStrings.hideCommentAnimationsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionComments,
                InterfaceSettings.hideCommentAnimations,
            ),
        )

        execute {
            // Every effect is wrapped here before it plays, and every player skips a missing one.
            gate(InterfaceSettings.hideCommentAnimations) {
                commentSurpriseConstructor.before {
                    paramOfType(COMMENT_SURPRISE).assign(nullObject)
                }
                log.info(
                    "Comment animations: ${commentSurpriseConstructor.descriptor} drops the comment's surprise effect."
                )
            }
        }
    }
