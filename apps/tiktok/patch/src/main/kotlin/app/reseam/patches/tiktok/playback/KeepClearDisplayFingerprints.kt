// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patches.tiktok.core.AWEME

internal const val VIDEO_CELL = "com.ss.android.ugc.aweme.feed.adapter.VideoViewCell"

// Each feed's Clear display controller.
private val clearDisplayPanel =
    klass("com.ss.android.ugc.feed.platform.panel.clearmode.ClearModePanelComponent")

internal val clearDisplayPanelCreated = clearDisplayPanel.method("onCreate")

// TikTok's own switch, which some feeds turn on, that keeps Clear display on across swipes.
internal val keepClearDisplayOnSwipe =
    method("keepClearDisplayOnSwipe") { strings("setSupportSwipeKeepImmersive: ") }

// Turns Clear display on or off for one video, leaving ads alone.
internal val setVideoClearDisplay =
    method("setVideoClearDisplay") {
        inClass(clearDisplayPanel)
        calls { owner(AWEME); name("isAd") }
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
