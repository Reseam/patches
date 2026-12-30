// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.playback.bindings.DailyLimit
import app.reseam.tiktok.settings.PlaybackSettings
import app.reseam.tiktok.settings.TikTokStrings

val dailyVideoLimit =
    patch(TikTokPatchStrings.dailyVideoLimit) {
        description(TikTokPatchStrings.dailyVideoLimitDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Playback,
                TikTokStrings.sectionPlayback,
                PlaybackSettings.dailyVideoLimit,
            ),
        )

        execute {
            appEntry { DailyLimit.init(application) }
            videoSelected.after { DailyLimit.videoShown(thisObject.call(videoOfCell)) }
            swipeHandlers.forEach {
                it.before { whenTrue(DailyLimit.isReached()) { returnFalse() } }
            }
            moveToVideo.before {
                val current = thisObject.call(currentPosition)
                val velocity = param(3)
                val automatic = thisObject.field(scrollsAutomatically)
                whenTrue(DailyLimit.refusesMove(current, param(0), velocity, automatic)) {
                    returnVoid()
                }
            }
            isFeedLoading.captureArgumentAs("feed", 0).before {
                val videos = capture("feed").field(feedVideos)
                whenNotNull(videos) {
                    whenTrue(DailyLimit.refusesRefresh(videos.call(loadedVideos))) {
                        jumpTo(refreshRefused)
                    }
                }
            }
        }
    }

private val feedPager = klass("com.ss.android.ugc.aweme.common.widget.VerticalViewPager")

private val pullToRefresh =
    klass("com.ss.android.ugc.aweme.feed.widget.FeedSwipeRefreshLayout")

private val swipeHandlers =
    listOf(feedPager, pullToRefresh).flatMap {
        listOf(it.method("onInterceptTouchEvent"), it.method("onTouchEvent"))
    }

private val currentPosition = feedPager.method("getCurrentItem")

private val moveToVideo =
    feedPager
        .method("setCurrentItemWithDefaultVelocity")
        .point {
            invokeVirtual { params(Type.Int, Type.Boolean, Type.Boolean, Type.Int) }
        }
        .callee("moveToVideo")

private val scrollsAutomatically =
    feedPager.method("setIsTriggerByAutoPlay").field("scrollsAutomatically") {
        type(Type.Boolean)
    }

private val refreshPanel =
    klass("com.ss.android.ugc.feed.platform.panel.refreshpanel.RefreshPanelComponent")

private val refreshFeed =
    method("refreshFeed") {
        inClass(refreshPanel)
        calls { name("setRefreshing") }
        returns(Type.Boolean)
    }

private val isFeedLoading =
    refreshFeed.point {
        invokeVirtual {
            params()
            returns(Type.Boolean)
        }
    }

// Where TikTok gives up on a refresh, such as without a network. The event it sends there ends the
// loading animation of the Home button.
private val refreshRefused = refreshFeed.point { invokeVirtual { name("setRefreshing") } }

private val feedVideos = isFeedLoading.callee("isFeedLoading").field("feedVideos") {}

private val loadedVideos =
    method("loadedVideos") {
        inClass(klass(feedVideos.type))
        name("getData")
    }
