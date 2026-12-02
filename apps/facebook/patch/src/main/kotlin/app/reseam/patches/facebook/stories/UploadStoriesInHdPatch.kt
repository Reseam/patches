// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.stories

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.StorySettings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.reserveLocal
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

private const val PUBLISH_PARAMS = "com.facebook.composer.publish.api.model.PublishPostParams"

val uploadStoriesInHd = patch(FacebookPatchStrings.uploadStoriesInHd) {
    description(FacebookPatchStrings.uploadStoriesInHdDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Home, FacebookStrings.sectionStories, StorySettings.uploadInHd))

    execute {
        val story = uploadOperation.reserveLocal("storyDestination", Type.Object)
        uploadOperation.before { local(story).assign(paramOfType(PUBLISH_PARAMS).field(storyDestination)) }
        gate(StorySettings.uploadInHd) {
            uploadQuality.before { whenNotNull(local(story)) { capture("quality").assign(string("raw")) } }
        }
    }
}

private val uploadOperation = method("uploadOperationForCreate") {
    strings("null media items: ")
    hasParam(PUBLISH_PARAMS)
}

private val storyDestination = klass(PUBLISH_PARAMS)
    .fieldOfType("Lcom/facebook/composer/publish/api/model/StoryDestinationParams;")

// The upload reader sizes the bitrate to the video only for "raw"; any other value gets its default.
private val uploadQuality = uploadOperation
    .point { invokeVirtual { owner("android.os.BaseBundle"); name("putString") }; argument(1) { string("video_upload_quality") } }
    .captureArgumentAs("quality", 2)
