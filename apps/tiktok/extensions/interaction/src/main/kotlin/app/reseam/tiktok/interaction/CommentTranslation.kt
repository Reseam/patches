// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")
@file:JvmName("CommentTranslation")

package app.reseam.tiktok.interaction

import app.reseam.runtime.Export
import com.ss.android.ugc.aweme.comment.model.Comment
import java.util.Collections

// Comments already sent for translation, so See original stays on the original.
private val requested: MutableSet<String> = Collections.synchronizedSet(HashSet())

/** True once for each comment TikTok can translate and has not translated yet. */
@Export
fun shouldTranslate(comment: Comment?): Boolean {
    if (comment == null || comment.isTranslated() || comment.isCommentTranslatable() != true)
        return false
    val cid = comment.getCid() ?: return false
    return requested.add(cid)
}
