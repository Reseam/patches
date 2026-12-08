// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patch.settings.whenEnabled
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.interaction.bindings.CommentTranslation
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

val alwaysTranslateComments =
    patch(TikTokPatchStrings.alwaysTranslateComments) {
        description(TikTokPatchStrings.alwaysTranslateCommentsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionComments,
                InterfaceSettings.alwaysTranslateComments,
            ),
        )

        execute {
            // Runs TikTok's own Translate action as each comment and reply appears.
            commentBind.after {
                whenEnabled(InterfaceSettings.alwaysTranslateComments) {
                    val body = thisObject.fieldOfType(commentBody.descriptor)
                    whenTrue(CommentTranslation.shouldTranslate(body.fieldOfType(COMMENT))) {
                        body.fieldOfType(translateComment.owner).call(translateComment)
                    }
                }
            }
            log.info(
                "Translate comments: ${commentBind.descriptor} translates each translatable comment through ${translateComment.descriptor}."
            )
        }
    }
