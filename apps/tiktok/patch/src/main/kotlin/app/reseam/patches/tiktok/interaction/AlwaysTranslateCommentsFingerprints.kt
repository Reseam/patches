// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.method

internal const val COMMENT = "com.ss.android.ugc.aweme.comment.model.Comment"

private val commentCell =
    klass("com.ss.android.ugc.aweme.commentv2.commentlist.powercell.BaseCommentCell")

// The bridge without payloads forwards to the cell's full bind, which every comment and reply cell
// runs through super.
private val commentBindBridge =
    method("commentBindBridge") {
        inClass(commentCell)
        name("onBindItemView")
        paramCount(1)
    }

internal val commentBind =
    method("commentBind") {
        inClass(commentCell)
        calledBy(commentBindBridge)
    }

// What the Translate button and the long-press Translate action call.
private val commentTranslator =
    klass(
        method("commentTranslatorReset") {
                name("resetTranslate")
                flags(AccessFlags.ABSTRACT)
            }
            .owner
    )

internal val translateComment = commentTranslator.method("translate")

// The cell's comment body, holding the bound comment and its translator.
internal val commentBody =
    klass("commentBody") {
        hasInstanceField(commentTranslator.descriptor)
        hasInstanceField(COMMENT)
    }
