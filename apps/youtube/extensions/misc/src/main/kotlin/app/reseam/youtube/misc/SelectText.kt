// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SelectText")

package app.reseam.youtube.misc

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import app.reseam.bundle.mainThreadHandler
import app.reseam.bundle.useReleasing
import app.reseam.runtime.Export
import app.reseam.youtube.core.dp
import app.reseam.youtube.core.showToast
import app.reseam.youtube.settings.AppearanceSettings
import app.reseam.youtube.settings.YouTubeStrings
import com.facebook.litho.TextContent
import kotlin.math.hypot

private val mainThread = mainThreadHandler()
private var pressed: PressedText? = null
private var pendingPress: Runnable? = null
private var selecting = false
private var downX = 0f
private var downY = 0f

private class PressedText(val host: View?, val content: () -> CharSequence?)

@Export
fun textTouched(text: Drawable, event: MotionEvent) {
    if (startsPress(event) { text.bounds })
        pressed = PressedText(text.callback as? View) { (text as TextContent).textItems.joinToString("\n") }
}

/** [textTouched] for a [text] that RenderNext draws on [host]. */
@Export
fun renderNextTextTouched(text: Any, event: MotionEvent, host: View) {
    if (startsPress(event) { boundsOf(text) }) pressed = PressedText(host) { contentOf(text) }
}

@Export external fun boundsOf(renderNextText: Any): Rect

@Export external fun contentOf(renderNextText: Any): CharSequence?

private inline fun startsPress(event: MotionEvent, bounds: () -> Rect): Boolean =
    event.actionMasked == MotionEvent.ACTION_DOWN && pressed == null && bounds().contains(event.x.toInt(), event.y.toInt())

// True consumes the rest of a gesture that opened the text.
@Export
fun touch(activity: Activity, event: MotionEvent): Boolean {
    if (!AppearanceSettings.longPressToSelectText.value) return false
    val consumed = selecting
    when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
            cancelPress()
            pressed = null
            selecting = false
            downX = event.rawX
            downY = event.rawY
            pendingPress = Runnable { select(activity) }
                .also { mainThread.postDelayed(it, ViewConfiguration.getLongPressTimeout().toLong()) }
        }
        MotionEvent.ACTION_MOVE ->
            if (hypot(event.rawX - downX, event.rawY - downY) > ViewConfiguration.get(activity).scaledTouchSlop) cancelPress()
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
            cancelPress()
            selecting = false
        }
    }
    return consumed
}

private fun cancelPress() {
    pendingPress?.let(mainThread::removeCallbacks)
    pendingPress = null
}

private fun select(activity: Activity) {
    pendingPress = null
    val text = pressed ?: return
    val host = text.host ?: return
    // YouTube handles long presses there itself.
    if (generateSequence(host) { it.parent as? View }.any { it.isLongClickable }) return
    val content = text.content()?.toString().orEmpty().ifBlank { return }
    selecting = true
    val now = SystemClock.uptimeMillis()
    MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0f, 0f, 0)
        .useReleasing(MotionEvent::recycle, activity.window::superDispatchTouchEvent)
    val padding = dp(20f)
    AlertDialog.Builder(activity)
        .setView(ScrollView(activity).apply {
            addView(TextView(activity).apply {
                this.text = content
                setTextIsSelectable(true)
                setPadding(padding, padding, padding, 0)
            })
        })
        .setPositiveButton(android.R.string.copy) { _, _ -> copy(activity, content) }
        .setNegativeButton(android.R.string.cancel, null)
        .show()
}

private fun copy(activity: Activity, content: String) {
    activity.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(null, content))
    // Android 13 and later confirm a copy themselves.
    if (Build.VERSION.SDK_INT < 33) showToast(YouTubeStrings.selectTextCopied, Toast.LENGTH_SHORT)
}
