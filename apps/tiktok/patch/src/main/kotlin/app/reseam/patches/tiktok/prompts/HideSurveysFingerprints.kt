// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.prompts

import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.ref
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patches.tiktok.core.AWEME

private const val COMMENT_SURVEY_ITEM = "com.ss.android.ugc.aweme.comment.experiment.CommentSurveyDataItem"

// A feed post's surveys, which replace the next post with a question about this one. Posts without
// one leave both fields null, which every caller checks.
internal val feedSurvey = klass(AWEME).method("getSurveyInfo")
internal val feedSurveys = klass(AWEME).method("getSurveyInfos")

// Since 48, the comment survey manager resolves each post's survey once, from the comment list or
// from settings, and every caller reads that result. Only it reads the post's comment list survey.
internal val commentSurveyResolvers =
    methods("commentSurveyResolvers") {
        params(AWEME)
        accesses {
            owner("com.ss.android.ugc.aweme.feed.model.AwemeCommentConfig")
            name("hasCommentListSurveyResponse")
        }
    }

// The resolved survey's class keeps one shared instance meaning no survey.
internal val noCommentSurvey =
    fieldTarget("noCommentSurvey") {
        val resolved = commentSurveyResolvers.all.single().returnType
        bytecode.findClass(resolved)!!.staticFields.single { it.fieldType == resolved }.ref
    }

// Before 48, the survey comes only from settings, through one static lookup that returns null for
// none. The list survey's own accessor returns the same type but is an instance method.
internal val settingsCommentSurveys =
    methods("settingsCommentSurveys") {
        returns(COMMENT_SURVEY_ITEM)
        paramCount(0)
        flags(AccessFlags.STATIC)
    }
