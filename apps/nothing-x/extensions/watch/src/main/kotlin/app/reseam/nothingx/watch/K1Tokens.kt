// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("K1Tokens")

package app.reseam.nothingx.watch

import android.app.Activity
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.os.PersistableBundle
import app.reseam.bundle.Logger
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.showToast
import app.reseam.nothingx.settings.NothingXStrings
import app.reseam.runtime.Export
import kotlin.concurrent.thread

@Export
fun show(activity: Activity) {
    thread(name = "reseam-k1-tokens") {
        val tokens = runCatching { watchTokens(activity) }.onFailure { Logger.error(it) { "Could not read the K1 tokens" } }
        activity.runOnUiThread { if (!activity.isDestroyed) show(activity, tokens.getOrNull()) }
    }
}

private fun show(activity: Activity, tokens: List<WatchToken>?) {
    val ui = ReseamPatches.bundle().ui(activity)
    val dialog = ui.dialog().title(NothingXStrings.k1Tokens).dismissAction(NothingXStrings.close)
    when {
        tokens == null -> dialog.message(NothingXStrings.k1TokensFailed)
        tokens.isEmpty() -> dialog.message(NothingXStrings.k1TokensEmpty)
        else -> {
            val list = ui.itemGroup()
            tokens.forEach { token -> list.add(ui.listItem(token.watch).supporting(token.k1).onClick { copy(activity, token) }) }
            dialog.message(NothingXStrings.k1TokensCopy).view(list)
        }
    }
    dialog.show()
}

private fun copy(activity: Activity, token: WatchToken) {
    val clip = ClipData.newPlainText(token.watch, token.k1)
    // Keeps the token out of the preview Android shows of copied text. Android before 13 ignores it.
    clip.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
    activity.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
    activity.showToast(NothingXStrings.k1TokenCopied)
}
