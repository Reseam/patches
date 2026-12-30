// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("DailyLimit")

package app.reseam.tiktok.playback

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.text.format.DateUtils
import android.widget.Toast
import app.reseam.runtime.Export
import app.reseam.tiktok.settings.PlaybackSettings
import app.reseam.tiktok.settings.TikTokStrings
import com.ss.android.ugc.aweme.feed.model.Aweme

private const val LAST_SHOWN = "last_shown"
private const val COUNT = "count"

private lateinit var app: Application
private lateinit var watched: SharedPreferences
private val shownToday = HashSet<String>()

@Export
fun init(application: Application) {
    app = application
    watched = application.getSharedPreferences("reseam_daily_video_limit", Context.MODE_PRIVATE)
}

@Export
fun videoShown(video: Aweme?) {
    val limit = limit()
    if (video == null || limit == null) return
    val earlier = countToday()
    if (earlier == 0) shownToday.clear()
    if (!shownToday.add(video.aid)) return
    val count = earlier + 1
    watched.edit().putLong(LAST_SHOWN, System.currentTimeMillis()).putInt(COUNT, count).apply()
    if (count == limit) showMessage()
}

@Export
fun isReached(): Boolean {
    val limit = limit()
    return limit != null && countToday() >= limit
}

// Going to the next video has a velocity, or none while TikTok scrolls automatically in the
// background. Opening a video further down the list has none either, and stays possible.
@Export
fun refusesMove(current: Int, next: Int, velocity: Int, automatic: Boolean): Boolean =
    next > current && (velocity != 0 || automatic) && isReached()

/** An empty feed, whose [videos] are null, may still load so there is a video after a restart. */
@Export
fun refusesRefresh(videos: Any?): Boolean =
    (videos != null && isReached()).also { if (it) showMessage() }

private fun limit(): Int? =
    PlaybackSettings.dailyVideoLimit.value.trim().toIntOrNull()?.takeIf { it > 0 }

private fun countToday(): Int =
    if (DateUtils.isToday(watched.getLong(LAST_SHOWN, 0))) watched.getInt(COUNT, 0) else 0

private fun showMessage() {
    Toast.makeText(app, TikTokStrings.dailyVideoLimitReached, Toast.LENGTH_SHORT).show()
}
