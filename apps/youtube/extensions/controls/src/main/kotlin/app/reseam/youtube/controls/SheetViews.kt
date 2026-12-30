// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.controls

import android.content.Context
import android.graphics.Typeface
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.TextView
import app.reseam.youtube.core.dp

fun View.padAsSheetRow() = setPadding(dp(16f), dp(12f), dp(16f), dp(12f))

fun sheetTitle(context: Context, title: String): TextView =
    sheetText(context, title, 18f).apply {
        typeface = Typeface.DEFAULT_BOLD
        padAsSheetRow()
    }

fun sheetText(context: Context, value: CharSequence, size: Float): TextView =
    TextView(context).apply {
        text = value
        textSize = size
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        gravity = Gravity.START
        setTextColor(foregroundColor(context))
    }

fun textButton(context: Context, textColor: Int, fill: Int, click: () -> Unit): Button =
    Button(context, null, 0).apply {
        setTextColor(textColor)
        textSize = 14f
        isAllCaps = false
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        gravity = Gravity.CENTER
        setPadding(dp(12f), 0, dp(12f), 0)
        background = ripple(textColor, roundedBackground(fill, 20f))
        setOnClickListener { click() }
    }
