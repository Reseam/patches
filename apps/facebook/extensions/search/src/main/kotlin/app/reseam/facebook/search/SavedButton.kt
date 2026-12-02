// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SavedButton")

package app.reseam.facebook.search

import android.content.Intent
import android.net.Uri
import android.util.TypedValue
import android.widget.ImageView
import android.widget.LinearLayout
import app.reseam.bundle.identifier
import app.reseam.facebook.settings.SearchSettings
import app.reseam.runtime.Export

private const val SAVED = "fb://saved"
private const val SIZE_DP = 40f
private const val PADDING_DP = 8f

@Export
fun attach(bar: LinearLayout) {
    if (!SearchSettings.savedButton.value) return
    val context = bar.context
    val icon = context.identifier("fb_ic_bookmark_24", "drawable").takeIf { it != 0 } ?: return
    fun dp(value: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics).toInt()
    val button = ImageView(context).apply {
        setImageResource(icon)
        setPadding(dp(PADDING_DP), dp(PADDING_DP), dp(PADDING_DP), dp(PADDING_DP))
        contentDescription = "Saved"
        setOnClickListener {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SAVED)).setPackage(context.packageName))
        }
    }
    bar.addView(button, LinearLayout.LayoutParams(dp(SIZE_DP), dp(SIZE_DP)))
}
