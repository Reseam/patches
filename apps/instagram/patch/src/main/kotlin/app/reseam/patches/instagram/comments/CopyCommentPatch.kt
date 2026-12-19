// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.comments

import app.reseam.instagram.comments.bindings.CommentCopy
import app.reseam.instagram.comments.bindings.CopyCommentClick
import app.reseam.instagram.settings.CommentSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

val copyComment = patch(InstagramPatchStrings.copyComment) {
    description(InstagramPatchStrings.copyCommentDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Social, InstagramStrings.sectionComments, CommentSettings.copyComment))

    execute {
        val copy = menuAction("instagram_copy_pano_outline_24")

        appEntry { CommentCopy.init(application) }
        CopyCommentClick.invoke.implement {
            CommentCopy.copy(thisObject.fieldOfType(Type.String))
            returnNull()
        }
        gate(CommentSettings.copyComment) {
            commentMenu.after {
                addCommentMenuItem(copy, newInstance(CopyCommentClick.descriptor, "(${Type.String})V", capture("comment").field(commentText)))
            }
        }
    }
}

// Editing reads the comment's text and no other string of it.
private val commentText = klass("$COMMENT_REPOSITORY\$editComment\$1").method("invokeSuspend")
    .point { field { owner(commentModel); type(Type.String) } }
    .field("commentText")
