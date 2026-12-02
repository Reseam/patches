// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.comments

import app.reseam.facebook.comments.bindings.CommentSheet
import app.reseam.facebook.settings.CommentSettings
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val commentSheetHeight = patch(FacebookPatchStrings.commentSheetHeight) {
    description(FacebookPatchStrings.commentSheetHeightDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Sharing, FacebookStrings.sectionComments, CommentSettings.sheetHeight))

    execute {
        sheetParams.before {
            val height = paramOfType(Type.Float)
            height.assign(CommentSheet.height(height))
        }
    }
}

private val sheetParams = method("sheetParams") {
    inClass(klass("com.facebook.ufiservices.flyout.params.PopoverParams"))
    name("<init>")
    paramCount(10)
}
