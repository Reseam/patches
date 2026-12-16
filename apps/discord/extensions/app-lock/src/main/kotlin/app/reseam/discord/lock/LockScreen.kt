// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.lock

import android.app.Activity
import android.app.Dialog
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import app.reseam.bundle.ReseamPatches
import app.reseam.discord.settings.DiscordStrings

/** Covers [activity] and asks for the phone's own lock. Cancelling leaves a button that asks again. */
internal class LockScreen(private val activity: Activity, private val onUnlocked: () -> Unit) {
    private val ui = ReseamPatches.bundle().ui(activity)
    private val chats = activity.findViewById<View>(android.R.id.content)

    private val dialog = object : Dialog(activity, android.R.style.Theme_DeviceDefault_NoActionBar) {
        @Suppress("OVERRIDE_DEPRECATION")
        override fun onBackPressed() {
            activity.moveTaskToBack(true)
        }
    }

    /** Android asks on a screen of its own, which stops [activity]. */
    var isAsking = false
        private set

    init {
        // Returning to the app, its window is drawn a frame before the dialog's.
        chats.alpha = 0f
        dialog.setContentView(content())
        dialog.window!!.setLayout(MATCH_PARENT, MATCH_PARENT)
        dialog.window!!.setBackgroundDrawable(ColorDrawable(ui.colors.surface))
        dialog.show()
        ask()
    }

    fun close() {
        chats.alpha = 1f
        dialog.dismiss()
    }

    private fun content() = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        addView(ui.text(DiscordStrings.appLocked, ui.type.titleLarge, ui.colors.onSurface), wrapContent())
        addView(ui.button(DiscordStrings.appUnlock) { ask() }, wrapContent().apply { topMargin = ui.px(16f) })
    }

    private fun wrapContent() = LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT)

    private fun ask() {
        isAsking = true
        confirmCredential(activity) { confirmed ->
            isAsking = false
            if (confirmed) onUnlocked()
        }
    }
}
