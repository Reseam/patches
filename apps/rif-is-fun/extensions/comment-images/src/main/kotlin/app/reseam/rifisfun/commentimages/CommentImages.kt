// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("CommentImages")

package app.reseam.rifisfun.commentimages

import android.graphics.drawable.Animatable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.SystemClock
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ImageSpan
import android.text.style.URLSpan
import android.widget.TextView
import app.reseam.runtime.Export

/** Draws each image and GIF a comment links to in place of its link, which still opens when tapped. */
@Export
fun show(body: TextView) {
    // Android 8 cannot decode animated images, so its links stay.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
    val text = body.text as? Spanned ?: return
    // Reddit writes an image as a link whose text is its own address. A link with other text was typed by someone.
    val images = text.getSpans(0, text.length, URLSpan::class.java)
        .filter { it.url == text.substring(text.getSpanStart(it), text.getSpanEnd(it)) }
        .mapNotNull { link -> imageAddress(link.url)?.let { link to it } }
    if (images.isEmpty()) return

    val shown = SpannableString(text)
    body.text = shown
    for ((link, address) in images) {
        CommentImageLoader.load(body.context, address) { image ->
            // Scrolled away, the view shows another comment by now.
            if (body.text.toString() != shown.toString()) return@load
            shown.setSpan(ImageSpan(image), shown.getSpanStart(link), shown.getSpanEnd(link), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            image.callback = Redraw(body)
            (image as? Animatable)?.start()
            body.text = shown
        }
    }
}

private class Redraw(private val view: TextView) : Drawable.Callback {
    override fun invalidateDrawable(who: Drawable) = view.invalidate()

    override fun scheduleDrawable(who: Drawable, what: Runnable, time: Long) {
        view.postDelayed(what, time - SystemClock.uptimeMillis())
    }

    override fun unscheduleDrawable(who: Drawable, what: Runnable) {
        view.removeCallbacks(what)
    }
}
