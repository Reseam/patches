// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.download

import app.reseam.facebook.download.bindings.Downloads
import app.reseam.facebook.download.bindings.PhotoViewerDownloads
import app.reseam.facebook.download.bindings.PostDownloads
import app.reseam.facebook.settings.DownloadSettings
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.patch.MethodTarget
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.literal
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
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

private const val MENU = "android.view.Menu"
private const val STORY_BUCKET = "com.facebook.stories.model.StoryBucket"

val downloadMedia = patch(FacebookPatchStrings.downloadMedia) {
    description(FacebookPatchStrings.downloadMediaDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck, queryVariables)
    settings(
        facebookSettings,
        section(
            FacebookSettingsPages.Advanced,
            FacebookStrings.sectionDownloads,
            DownloadSettings.saveAnyStory,
            DownloadSettings.downloadVideos,
            DownloadSettings.downloadFolder,
        ),
    )

    execute {
        // Asks the feed for each video's HD link.
        forceQueryVariables(DownloadSettings.downloadVideos, mapOf("enable_hd" to true))
        postMenuFilled.captureArgumentAs("menu", 1).captureArgumentAs("view", 2).captureArgumentAs("post", 3).after {
            val unit = capture("post").field(klass(videoMenu.parameterTypes[2]).fieldOfType(Type.Object))
            PostDownloads.addRow(capture("menu"), capture("view"), unit, int(downloadIcon.writer(1).instruction.literal!!.toInt()))
        }
        addReelDownload()
        // Facebook offers its own row on a few of your own videos and Save photo where the owner allows it.
        gate(DownloadSettings.downloadVideos) {
            videoMenu.downloadAllowed().captureAs("allowed").after { capture("allowed").assign(bool(false)) }
            photoMenu.downloadAllowed().captureAs("allowed").after { capture("allowed").assign(bool(true)) }
        }
        savePhoto.before {
            val viewer = thisObject.field(klass(savePhoto.owner).fieldOfType(photoMenu.owner))
            val context = viewer.field(klass(photoMenu.owner).fieldOfType(Type.Context))
            val action = PhotoViewerDownloads.saveAction(context, param(0))
            whenNotNull(action) { returnValue(action) }
        }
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

private val videoMenu = method("videoMenu") { strings("DOWNLOAD_VIDEO"); hasParam(MENU) }

private val downloadIcon = videoMenu.point { string("DOWNLOAD_VIDEO") }.previous { invokeInterface { owner("android.view.MenuItem"); name("setIcon") } }

// Shows the menu behind the three dots of any post, once the post's own kind of menu has filled it.
private val postMenu = method("postMenu") {
    flags(AccessFlags.STATIC)
    calls { name(videoMenu.name); params(*videoMenu.parameterTypes.toTypedArray()) }
}

private val postMenuFilled = postMenu.point { invokeVirtual { name(videoMenu.name); hasParam(MENU) } }

private val savePhoto = method("savePhoto") { name("newSavePhotoAction") }

// The menu of the full-screen photo viewer.
private val photoMenu = method("photoMenu") { calls(savePhoto) }

private fun MethodTarget.downloadAllowed() =
    point { literal("can_viewer_download".hashCode().toLong()) }
        .next { invokeVirtual { params(Type.Int); returns(Type.Boolean) } }
        .next { resultOf(Type.Boolean) }
