// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.points
import app.reseam.patches.tiktok.core.AWEME
import app.reseam.patches.tiktok.core.VIDEO_ITEM_PARAMS

private val videoAuthorInfoVM =
    klass("com.ss.android.ugc.aweme.feed.assem.videoauthorinfo.VideoAuthorInfoVM")

// The line under the author's name: titleViewText, titleViewVisible, titleViewTabletFollowVisible,
// titleVerifyInfo, postTimeText.
private val authorInfoState =
    klass("authorInfoState") { strings("VideoAuthorInfoState(titleViewText=") }

internal val authorInfoUpdate = videoAuthorInfoVM.method("paramSync2StateAccept")

internal val authorInfoStateConstructor =
    authorInfoState.method("<init>") { calledBy(authorInfoUpdate) }

private val awemeCreateTime = klass(AWEME).method("getCreateTime")

// TikTok formats its own post time only for a video with a creation time. The update reads it
// once to check it and once to format it, whether a helper or inline code builds the text, so
// these reads are changed rather than the formatting.
internal val authorInfoCreateTimes =
    authorInfoUpdate.points("authorInfoCreateTimes") {
        calls(awemeCreateTime)
        then { resultOf(Type.Long) }
    }

// Only the update has the video at hand; the constructor itself also serves a state copy that
// keeps its text, so the update's calls are hooked rather than the constructor.
internal val authorInfoStateBuilds =
    authorInfoUpdate.points("authorInfoStateBuilds") { calls(authorInfoStateConstructor) }

internal val videoItemAweme = klass(VIDEO_ITEM_PARAMS).method("getAweme")
