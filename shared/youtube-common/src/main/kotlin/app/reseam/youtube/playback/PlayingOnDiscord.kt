// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.playback

import app.reseam.discordstatus.DiscordActivity
import app.reseam.discordstatus.DiscordStatus
import app.reseam.discordstatus.clearDiscordStatus
import app.reseam.discordstatus.setDiscordStatus
import app.reseam.youtube.core.ActiveAccount
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtubecommon.settings.YouTubeCommonSettings

/** Keeps the Discord status of the user on what plays in [app], as long as [shows] allows it. */
class PlayingOnDiscord(private val activity: DiscordActivity, private val app: String, private val shows: () -> Boolean = { true }) {
    fun start() = PlayingVideo.observe(::update)

    private fun update() {
        if (YouTubeCommonSettings.discordStatus.value && PlayingVideo.started && isPublic && shows())
            setDiscordStatus(YouTubeContext.applicationContext, status() ?: return)
        else clearDiscordStatus(YouTubeContext.applicationContext)
    }

    private val isPublic
        get() = PlayingVideo.videoId in PublicVideos && !ActiveAccount.isIncognito

    private fun status(): DiscordStatus? {
        val details = PlayingVideo.details ?: return null
        val title = details.title?.ifEmpty { null } ?: return null
        val time = PlayingVideo.time ?: return null
        // A live stream has no length, and its time can count from months ago.
        val isLive = details.length <= 0
        val start = System.currentTimeMillis() - if (isLive) 0 else (time / PlayingVideo.speed).toLong()
        return DiscordStatus(
            activity,
            app,
            title,
            artist = details.artist.orEmpty(),
            cover = "https://i.ytimg.com/vi/${PlayingVideo.videoId}/hqdefault.jpg",
            start,
            end = if (isLive) null else start + (details.length / PlayingVideo.speed).toLong(),
        )
    }
}
