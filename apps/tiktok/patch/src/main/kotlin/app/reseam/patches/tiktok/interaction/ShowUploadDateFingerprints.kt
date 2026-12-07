// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.points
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

// TikTok's own post time: the view model's only String helper, called only by the update.
internal val authorInfoTime =
    method("authorInfoTime") {
        inClass(videoAuthorInfoVM)
        params(Type.String)
    }

// Only the update has the video at hand; the constructor itself also serves a state copy that
// keeps its text, so the update's calls are hooked rather than the constructor.
internal val authorInfoStateBuilds =
    authorInfoUpdate.points("authorInfoStateBuilds") { calls(authorInfoStateConstructor) }

internal val videoItemAweme = klass(VIDEO_ITEM_PARAMS).method("getAweme")
