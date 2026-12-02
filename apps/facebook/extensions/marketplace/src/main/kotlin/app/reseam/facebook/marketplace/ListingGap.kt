// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ListingGap")

package app.reseam.facebook.marketplace

import android.app.Application
import android.view.View
import androidx.core.graphics.Insets
import app.reseam.bundle.resumedActivity
import app.reseam.bundle.trackResumedActivity
import app.reseam.runtime.Export

@Export
fun init(application: Application) = trackResumedActivity(application)

// Some phones already lay the React Native page out below the status bar, and the page pads by the inset again.
@Export
fun trim(insets: Insets): Insets {
    val content = resumedActivity()?.findViewById<View>(android.R.id.content) ?: return insets
    val location = IntArray(2).also(content::getLocationInWindow)
    val belowContent = content.rootView.height - (location[1] + content.height)
    return Insets.of(
        insets.left,
        (insets.top - location[1]).coerceAtLeast(0),
        insets.right,
        (insets.bottom - belowContent).coerceAtLeast(0),
    )
}
