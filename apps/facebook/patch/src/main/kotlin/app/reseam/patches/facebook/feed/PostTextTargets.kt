// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.feed

import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

private const val SPANNABLE_STRING = "android.text.SpannableString"
private const val CHARACTER_STYLE = "android.text.style.CharacterStyle"

// The post body's line limit, keyed like every GraphQL model field by its name's hash.
private val LINE_LIMIT_KEY = "message_truncation_line_limit".hashCode().toLong()

private val postBody = method("postBody") {
    literals(LINE_LIMIT_KEY)
    returns("android.text.Spannable")
}

// Null when the text fits, and Facebook then shows it whole.
internal val postTextCut = postBody
    .point { invokeStatic { returns(SPANNABLE_STRING); hasParam(CHARACTER_STYLE) } }
    .next { resultOf() }

internal val postLineLimits = methods("postLineLimits") {
    literals(LINE_LIMIT_KEY)
    returns(Type.Int)
}

private val commentBody = method("commentBody") { strings("Companion.getBodyText") }

private val commentCutCall = commentBody.point { invokeStatic { returns(SPANNABLE_STRING); hasParam(CHARACTER_STYLE) } }

internal val commentTextCut = commentCutCall.next { resultOf() }

internal val commentLineLimit = commentCutCall.previous { invokeStatic { params(Type.Int, Type.Int) } }
