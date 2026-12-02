// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PostText")

package app.reseam.facebook.feed

import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import app.reseam.facebook.settings.PostSettings
import app.reseam.runtime.Export

private fun lines(choice: String, lines: Int) = choice.toIntOrNull() ?: lines

@Export
fun postLines(lines: Int): Int = lines(PostSettings.postLines.value, lines)

@Export
fun commentLines(lines: Int): Int = lines(PostSettings.commentLines.value, lines)

// Facebook shows the whole text when the cut comes back null.
@Export
fun postCut(cut: SpannableString?): SpannableString? = if (PostSettings.fullPostText.value) null else cut

@Export
fun commentCut(cut: SpannableString?): SpannableString? = if (PostSettings.fullComments.value) null else cut

@Export
fun keepsCycling(cycling: Boolean): Boolean = cycling && !PostSettings.showDates.value

@Export
fun hidesSong(): Boolean = PostSettings.hideSong.value

@Export
fun time(time: CharSequence?): CharSequence? {
    if (time == null || !PostSettings.boldTime.value) return time
    return SpannableString(time).apply { setSpan(StyleSpan(Typeface.BOLD), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
}
