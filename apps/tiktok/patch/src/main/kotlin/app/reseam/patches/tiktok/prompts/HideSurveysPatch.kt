// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.prompts

import app.reseam.patch.dex.ref
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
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
                feedSurvey.alwaysReturnNull()
                feedSurveys.alwaysReturnNull()
                commentSurvey.before { returnValue(staticField(noCommentSurvey)) }
            }
        }
    }

private val feedSurvey = klass(AWEME).method("getSurveyInfo")

private val feedSurveys = klass(AWEME).method("getSurveyInfos")

private val commentSurvey =
    method("commentSurvey") {
        params(AWEME)
        accesses {
            owner("com.ss.android.ugc.aweme.feed.model.AwemeCommentConfig")
            name("hasCommentListSurveyResponse")
        }
    }

private val noCommentSurvey =
    fieldTarget("noCommentSurvey") {
        val survey = commentSurvey.returnType
        klass(survey).classDef.staticFields.single { it.fieldType == survey }.ref
    }
