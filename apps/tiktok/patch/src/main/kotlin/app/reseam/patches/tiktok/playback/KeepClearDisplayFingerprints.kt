// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patches.tiktok.core.AWEME

internal const val VIDEO_CELL = "com.ss.android.ugc.aweme.feed.adapter.VideoViewCell"

private val clearDisplayPanel =
    klass("com.ss.android.ugc.feed.platform.panel.clearmode.ClearModePanelComponent")

private val resetClearDisplay =
    method("resetClearDisplay") {
        inClass(clearDisplayPanel)
        strings("resetClearMode")
    }

// Swiping away from a video resets its Clear display, which also turns it off for the whole feed.
// Besides the reset, the Clear display panel's swipe listener only logs the swipe.
internal val swipeResetsClearDisplay =
    method("swipeResetsClearDisplay") {
        name("onPageUnSelected")
        calls(resetClearDisplay)
    }

// Turns Clear display on or off for one video.
internal val setVideoClearDisplay =
    method("setVideoClearDisplay") {
        inClass(klass(VIDEO_CELL))
        strings("exit_clearmode")
    }

private val clearDisplayRequest =
    method("clearDisplayRequest") { strings("request clear display from ") }

// Whether a feed, named by its event type, is in Clear display.
internal val feedInClearDisplay =
    method("feedInClearDisplay") {
        strings("scene_key_")
        returns(Type.Boolean)
        calledBy(clearDisplayRequest)
    }

// The store of every feed's Clear display state.
internal val clearDisplayStates =
    method("clearDisplayStates") {
        calledBy(clearDisplayRequest)
        returns(feedInClearDisplay.owner)
    }

internal val videoSelected = klass(VIDEO_CELL).method("onPageSelected")

internal val videoOfCell = klass(VIDEO_CELL).method("getAweme")

internal val videoIsAd = klass(AWEME).method("isAd")
