// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.misc

import android.os.SystemClock
import android.view.MotionEvent
import app.reseam.bundle.useReleasing

/** Ends the touch [dispatch] delivers to, so it does not count as a tap or a long press there. */
internal fun cancelTouch(dispatch: (MotionEvent) -> Boolean) {
    val now = SystemClock.uptimeMillis()
    MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0f, 0f, 0).useReleasing(MotionEvent::recycle, dispatch)
}
