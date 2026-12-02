// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.download

import app.reseam.facebook.download.bindings.Downloads
import app.reseam.facebook.settings.DownloadSettings
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FB_USER_SESSION
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.STORY_CARD
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck
import app.reseam.patches.facebook.graphql.forceQueryVariables
import app.reseam.patches.facebook.graphql.queryVariables

private const val STORY_BUCKET = "com.facebook.stories.model.StoryBucket"
val downloadMedia = patch(FacebookPatchStrings.downloadMedia) {
    description(FacebookPatchStrings.downloadMediaDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck, queryVariables)
    settings(facebookSettings, section(FacebookSettingsPages.Advanced, FacebookStrings.sectionDownloads, DownloadSettings.saveAnyStory, DownloadSettings.downloadVideos))

    execute {
        // Asks the feed for the download links that Facebook's own Download video row needs.
        forceQueryVariables(DownloadSettings.downloadVideos, mapOf("enable_download" to true, "enable_hd" to true))
        storySaveAllowed.captureAs("canSave").after { capture("canSave").assign(Downloads.canSaveStory(capture("canSave"))) }
    }
}

private val storyMenu = method("storyMenu") {
    inClass(klass("com.facebook.stories.viewer.ui.buckets.regular.topbar.menu.StoryViewerMoreButtonCallback"))
    flags(AccessFlags.STATIC)
    paramCount(3)
    returns(Type.Void)
    calls { params(FB_USER_SESSION, STORY_BUCKET, STORY_CARD); returns(Type.Boolean) }
}

// Facebook's own Save row, which it offers only on stories you may save.
private val storySaveAllowed = storyMenu
    .point { invokeVirtual { params(FB_USER_SESSION, STORY_BUCKET, STORY_CARD); returns(Type.Boolean) } }
    .next { resultOf(Type.Boolean) }
