// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.AWEME
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.playback.bindings.ClearDisplay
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
            ClearDisplay.isFeedClear.implement {
                val feed = param(0).cast(videoCell.descriptor).call(feedOfCell)
                returnValue(call(clearDisplayStates).call(feedInClearDisplay, feed))
            }
            ClearDisplay.setClear.implement {
                val cell = param(0).cast(videoCell.descriptor)
                cell.call(setVideoClearDisplay, param(1), bool(false))
                returnVoid()
            }
            gate(PlaybackSettings.keepClearDisplay) {
                swipeResetsClearDisplay.alwaysReturn()
                setVideoClearDisplay.after { ClearDisplay.remember(thisObject, param(0)) }
                // A video's buttons are built after it is bound and miss a state set before that.
                swipeStateChanged.before {
                    cellsAround.forEach {
                        val cell = thisObject.call(this)
                        whenInstanceOf(cell, videoCell.descriptor) {
                            syncVideo(cell.cast(videoCell.descriptor))
                        }
                    }
                }
                videoSelected.after { syncVideo(thisObject) }
            }
        }
    }

private fun CodeScope.syncVideo(cell: ValueRef) {
    val video = cell.call(videoOfCell)
    whenNotNull(video) { whenFalse(video.call(videoIsAd)) { ClearDisplay.sync(cell) } }
}

private val feedPanel = klass("com.ss.android.ugc.aweme.feed.panel.BaseListFragmentPanel")

private val swipeStateChanged = feedPanel.method("onPageScrollStateChanged")

private val cellsAround =
    methods("cellsAround") {
        inClass(feedPanel)
        params()
        returns(resetClearDisplay.parameterTypes[1])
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
