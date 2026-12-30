// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("CommentTranslation")

package app.reseam.tiktok.interaction

import app.reseam.runtime.Export
import com.ss.android.ugc.aweme.comment.model.Comment
import java.util.concurrent.ConcurrentHashMap

private val requested: MutableSet<String> = ConcurrentHashMap.newKeySet()

/** True once per comment, so See original is not translated again. */
@Export
fun shouldTranslate(comment: Comment): Boolean =
    !comment.isTranslated &&
        comment.isCommentTranslatable() == true &&
        comment.cid?.let(requested::add) == true
