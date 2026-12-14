// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.prompts

import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

val hideSurveys =
    patch(TikTokPatchStrings.hideSurveys) {
        description(TikTokPatchStrings.hideSurveysDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.SearchAndApp,
                TikTokStrings.sectionApp,
                InterfaceSettings.hideSurveys,
            ),
        )

        execute {
            gate(InterfaceSettings.hideSurveys) {
                listOf(feedSurvey, feedSurveys).forEach { survey ->
                    survey.alwaysReturnNull()
                    log.info("Hide surveys: ${survey.descriptor} gives posts no feed survey.")
                }

                if (commentSurveyResolvers.all.isNotEmpty()) {
                    val resolver = commentSurveyResolvers.all.single()
                    resolver.before { returnValue(staticField(noCommentSurvey)) }
                    log.info("Hide surveys: ${resolver.descriptor} resolves no comment survey.")
                } else if (settingsCommentSurveys.all.isNotEmpty()) {
                    val lookup = settingsCommentSurveys.all.single()
                    lookup.alwaysReturnNull()
                    log.info("Hide surveys: ${lookup.descriptor} finds no comment survey.")
                } else error("Unsupported TikTok version: no comment survey lookup")
            }
        }
    }
