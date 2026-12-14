// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.prompts

import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patches.tiktok.core.AWEME

// A feed post's surveys, which replace the next post with a question about this one. Posts without
// one leave both fields null, which every caller checks.
internal val feedSurvey = klass(AWEME).method("getSurveyInfo")
internal val feedSurveys = klass(AWEME).method("getSurveyInfos")
