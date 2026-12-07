// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.prompts

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods

private val pushGuide =
    klass("com.ss.android.ugc.aweme.unifiedauth.push.UniAuthGuidePopupServiceImpl")

// The push guide service's only Boolean method decides whether its prompt may show.
internal val promptCheck =
    method("promptCheck") {
        inClass(pushGuide)
        returns(Type.Boolean)
    }

internal val promptPickers = pushGuide.methods("promptPickers") { returns("java.lang.Class") }
