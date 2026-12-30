// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.sponsorblock

import android.util.LruCache
import app.reseam.runtime.Export
import app.reseam.youtube.sponsorblock.common.Segment
import app.reseam.youtube.sponsorblock.common.SegmentSession
import app.reseam.youtube.sponsorblock.common.fetchSponsorBlockSegments
import app.reseam.youtube.video.VideoInformation
import app.reseam.youtubecommon.settings.SponsorBlockSettings

internal object SponsorBlockSession {
    private val session =
        SegmentSession({ fetchSponsorBlockSegments(it, Segment.Category.entries) }) { SponsorBlockPlayback.refresh() }
    private val videos = LruCache<String, String>(16)
    private var playing = ""
    private var opened = ""

    val segments
        get() = session.segments

    val videoId
        get() = session.videoId

    val isCurrent: Boolean
        get() = opened == playing

    @Export
    @JvmStatic
    fun setVideo(id: String?, cpn: String?) {
        if (id.isNullOrEmpty() || cpn.isNullOrEmpty()) return
        sponsorBlockMain.post {
            videos.put(cpn, id)
            if (cpn == playing) open(cpn)
        }
    }

    fun follow(cpn: String) {
        playing = cpn
        open(cpn)
    }

    private fun open(cpn: String) {
        if (cpn == opened) return
        val id = videos[cpn] ?: return
        opened = cpn
        if (!session.open(id)) return
        SponsorBlockSkips.reset()
        updateOverlay(null)
        refreshPanel()
        if (!SponsorBlockSettings.sbEnabled.value || VideoInformation.lastVideoIdIsShort) return
        session.load()
    }
}
