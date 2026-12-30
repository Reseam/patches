// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.AWEME
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.PlaybackSettings
import app.reseam.tiktok.settings.TikTokStrings

val keepClearDisplay =
    patch(TikTokPatchStrings.keepClearDisplay) {
        description(TikTokPatchStrings.keepClearDisplayDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Playback,
                TikTokStrings.sectionPlayback,
                PlaybackSettings.keepClearDisplay,
            ),
        )

        execute {
            gate(PlaybackSettings.keepClearDisplay) {
                swipeResetsClearDisplay.alwaysReturn()
                // TikTok carries Clear display only to the videos next to the one it was turned on
                // in.
                videoSelected.after {
                    val video = thisObject.call(videoOfCell)
                    whenNotNull(video) { whenTrue(video.call(videoIsAd)) { returnVoid() } }
                    val feed = thisObject.call(feedOfCell)
                    val clear = call(clearDisplayStates).call(feedInClearDisplay, feed)
                    thisObject.call(setVideoClearDisplay, clear, bool(false))
                }
            }
        }
    }

private val resetClearDisplay =
    method("resetClearDisplay") {
        inClass(klass("com.ss.android.ugc.feed.platform.panel.clearmode.ClearModePanelComponent"))
        strings("resetClearMode")
    }

private val swipeResetsClearDisplay =
    method("swipeResetsClearDisplay") {
        name("onPageUnSelected")
        calls(resetClearDisplay)
    }

private val setVideoClearDisplay =
    method("setVideoClearDisplay") {
        inClass(videoCell)
        strings("exit_clearmode")
    }

private val clearDisplayRequest =
    method("clearDisplayRequest") { strings("request clear display from ") }

private val feedInClearDisplay =
    method("feedInClearDisplay") {
        strings("scene_key_")
        returns(Type.Boolean)
        calledBy(clearDisplayRequest)
    }

private val clearDisplayStates =
    method("clearDisplayStates") {
        calledBy(clearDisplayRequest)
        returns(feedInClearDisplay.owner)
    }

private val feedOfCell = videoCell.method("getEventType")

private val videoIsAd = klass(AWEME).method("isAd")
