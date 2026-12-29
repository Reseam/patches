// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("InboxTitle")

package app.reseam.instagram.inbox

import android.view.GestureDetector
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import app.reseam.bundle.identifier
import app.reseam.instagram.ghost.switchGhostMode
import app.reseam.instagram.settings.GhostSettings
import app.reseam.runtime.Export

@Export fun isUsed(): Boolean = hidesChats || GhostSettings.quickSwitch.value

@Export
fun attach(actionBar: View) {
    val title = actionBar.findViewById<View>(actionBar.context.identifier("igds_action_bar_title", "id"))
    val gestures = GestureDetector(title.context, TitleGestures(title))
    title.setOnTouchListener { _, event -> isUsed() && gestures.onTouchEvent(event) }
}

private class TitleGestures(private val title: View) : GestureDetector.SimpleOnGestureListener() {
    override fun onDown(event: MotionEvent): Boolean = true

    override fun onSingleTapUp(event: MotionEvent): Boolean = !hidesChats && title.performClick()

    override fun onSingleTapConfirmed(event: MotionEvent): Boolean = hidesChats && title.performClick()

    override fun onDoubleTap(event: MotionEvent): Boolean {
        if (hidesChats) toggleReveal()
        return hidesChats
    }

    override fun onLongPress(event: MotionEvent) {
        if (!GhostSettings.quickSwitch.value) return
        title.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        switchGhostMode(title.context)
    }
}
