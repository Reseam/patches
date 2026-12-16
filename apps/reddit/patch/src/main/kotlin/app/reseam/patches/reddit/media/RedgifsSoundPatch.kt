// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.media

import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.reddit.RedditPatchStrings
import app.reseam.patches.reddit.core.REDDIT
import app.reseam.patches.reddit.core.redditSettings
import app.reseam.reddit.media.bindings.RedgifsVideo
import app.reseam.reddit.settings.RedditSettings
import app.reseam.reddit.settings.RedditStrings
import app.reseam.redditclient.bindings.Redgifs

private const val LINK = "com.reddit.domain.model.Link"

val redgifsSound = patch(RedditPatchStrings.redgifsSound) {
    description(RedditPatchStrings.redgifsSoundDescription)
    compatibleWith(REDDIT)
    settings(redditSettings, section(RedditStrings.sectionMedia, RedditSettings.redgifsSound))

    execute {
        gate(RedditSettings.redgifsSound) {
            link.method("getMedia").after { returnValue(RedgifsVideo.mediaWithSound(result, linkedUrl())) }
            link.method("getPreview").after { returnValue(RedgifsVideo.previewWithSound(result, linkedUrl())) }
            link.method("getMediaSynthesis").after { returnValue(RedgifsVideo.synthesisWithSound(result, linkedUrl())) }
            // Reddit names a video by the first part of its path, which every Redgifs playlist shares.
            mediaId.before {
                val video = Redgifs.playlistVideo(param(0))
                whenNotNull(video) { returnValue(video) }
            }
        }
    }
}

private val link = klass(LINK)

private val mediaId = method("mediaId") {
    strings("3p")
    params(Type.String)
    returns(Type.String)
}

private fun CodeScope.linkedUrl() = thisObject.callVirtual(LINK, "getUrl", "()Ljava/lang/String;")
