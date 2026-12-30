// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtubemusic.playback

import android.content.Context
import android.text.method.DigitsKeyListener
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import app.reseam.youtube.core.dp
import app.reseam.youtube.playback.PlayingVideo
import app.reseam.youtubemusic.settings.YouTubeMusicStrings
import java.util.Locale
import kotlin.math.roundToLong

internal class TimeFields(context: Context) : LinearLayout(context) {
    init {
        orientation = VERTICAL
        setPadding(dp(24f), dp(8f), dp(24f), 0)
    }

    fun add(label: String, time: Long): EditText {
        val field =
            EditText(context).apply {
                id = View.generateViewId()
                keyListener = DigitsKeyListener.getInstance("0123456789:.")
                setText(formatTime(time))
            }
        val name =
            TextView(context).apply {
                text = label
                labelFor = field.id
            }
        val now =
            Button(context, null, android.R.attr.borderlessButtonStyle).apply {
                text = YouTubeMusicStrings.loopPartNow
                contentDescription = "$label: ${YouTubeMusicStrings.loopPartNow}"
                setOnClickListener { PlayingVideo.time?.let { field.setText(formatTime(it)) } }
            }
        val row = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        row.addView(name, LayoutParams(dp(72f), LayoutParams.WRAP_CONTENT))
        row.addView(field, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        row.addView(now)
        addView(row)
        return field
    }
}

private fun formatTime(time: Long): String =
    String.format(Locale.ROOT, "%d:%02d.%d", time / 60_000, time / 1000 % 60, time / 100 % 10)

/** Milliseconds of a time such as 1:02.5 or 62.5, null when it is none. */
internal fun parseTime(text: CharSequence): Long? {
    val parts = text.split(':').map { it.toDoubleOrNull() ?: return null }
    return (parts.fold(0.0) { total, part -> total * 60 + part } * 1000).roundToLong()
}
