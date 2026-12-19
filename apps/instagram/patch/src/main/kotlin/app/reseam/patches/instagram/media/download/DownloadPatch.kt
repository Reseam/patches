// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.media.download

import app.reseam.instagram.download.bindings.DownloadOption
import app.reseam.instagram.download.bindings.FeedMenuOption
import app.reseam.instagram.download.bindings.MediaDownloader
import app.reseam.instagram.download.bindings.MediaMeta
import app.reseam.instagram.refs.bindings.User
import app.reseam.instagram.settings.DownloadSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.FRAGMENT_ACTIVITY
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.MEDIA_OPTION
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.internal.InstagramMediaGraph
import app.reseam.patches.instagram.refs.mediaRefs
import app.reseam.patches.instagram.refs.userRefs

val downloadMedia = patch(InstagramPatchStrings.downloadMedia) {
    description(InstagramPatchStrings.downloadMediaDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(mediaRefs)
    dependsOn(userRefs)
    settings(
        instagramSettings,
        section(InstagramSettingsPages.Media, InstagramStrings.sectionDownloads, DownloadSettings.folder, DownloadSettings.subfolderPerProfile, DownloadSettings.showToast),
    )

    execute {
        installFeedMenuClick()
        installFeedMenuItem()
        installFeedSimplifiedMenu()
        installReelsMenuItem()
        installReelsMenuClick()
        installStoryMenu()
        implementMediaMeta()
        FeedMenuOption.option.implement {
            returnValue(param(0).cast(InstagramMediaGraph.feedMenuRow.descriptor).fieldOfType(MEDIA_OPTION))
        }
        FeedMenuOption.setLabel.implement {
            param(0).cast(InstagramMediaGraph.feedMenuRow.descriptor).set(InstagramMediaGraph.feedMenuRowLabel, param(1))
            returnVoid()
        }
        DownloadOption.isDownload.implement {
            whenEqual(param(0), enumValue(MEDIA_OPTION, "DOWNLOAD")) { returnTrue() }
            returnFalse()
        }
    }
}

private fun PatchRuntime.installFeedMenuClick() {
    val graph = InstagramMediaGraph
    graph.feedClickHandler.before {
        val handler = thisObject
        val mediaValue = call(graph.feedMediaGetter, handler)
        val contextValue = handler.fieldOfType(FRAGMENT_ACTIVITY)
        val currentIndex = handler.field(graph.feedCarouselIndex)
        val handled = MediaDownloader.handleFeedMenuClick(mediaValue, param(0), contextValue, currentIndex)
        whenTrue(handled) {
            returnVoid()
        }
    }
}

private fun PatchRuntime.installFeedMenuItem() {
    val graph = InstagramMediaGraph
    val label = resources.addString("reseam_download", "Download")?.toInt()
        ?: error("Could not add download label")
    graph.feedMenuAppendRow.after {
        val option = enumValue(MEDIA_OPTION, "DOWNLOAD")
        val rows = paramOfType(Type.ArrayList)
        whenFalse(MediaDownloader.hasDownloadOption(rows, option)) {
            call(graph.feedMenuAddItem, option, param(2), param(3), rows, int(label))
        }
        MediaDownloader.labelDownloadOption(rows, option)
    }
}

private fun PatchRuntime.installFeedSimplifiedMenu() {
    InstagramMediaGraph.feedSimplifiedAllowedOptions.after {
        returnValue(MediaDownloader.withDownloadOption(result, enumValue(MEDIA_OPTION, "DOWNLOAD")))
    }
}

private fun PatchRuntime.installReelsMenuClick() {
    val graph = InstagramMediaGraph
    graph.reelsClickHandler.before {
        whenEqual(param(0), enumValue(MEDIA_OPTION, "DOWNLOAD")) {
            val mediaValue = call(graph.reelsMediaGetter, thisObject)
            val contextValue = thisObject.fieldOfType(FRAGMENT_ACTIVITY)
            MediaDownloader.downloadMedia(mediaValue, contextValue)
            returnVoid()
        }
    }
}

private fun PatchRuntime.installReelsMenuItem() {
    val row = InstagramMediaGraph.reelsRowAdder
    // Instagram adds its own Download to the menu of your reels, after the row this patch adds.
    row.before {
        whenEqual(param(1), enumValue(MEDIA_OPTION, "DOWNLOAD")) {
            whenFalse(MediaDownloader.addReelsDownload(param(2))) { returnVoid() }
        }
    }
    row.after {
        whenFalse(MediaDownloader.hasReelsDownload(param(2))) {
            thisObject.call(row, param(0), enumValue(MEDIA_OPTION, "DOWNLOAD"), param(2), param(3))
        }
    }
}

private fun PatchRuntime.installStoryMenu() {
    val graph = InstagramMediaGraph
    graph.storyLabelArrays.forEach {
        after { returnValue(MediaDownloader.appendStoryDownload(result)) }
    }
    graph.storyDispatchers.forEach {
        before {
            val matched = MediaDownloader.isStoryDownload(lastParam)
            whenTrue(matched) {
                MediaDownloader.downloadStory(paramOfType(graph.storyActionSheet.descriptor))
                returnVoid()
            }
        }
    }
}

private fun PatchRuntime.implementMediaMeta() {
    val graph = InstagramMediaGraph
    MediaMeta.username.implement {
        whenNotNull(param(0)) {
            returnValue(User.username(User.fromMedia(param(0))))
        }
        returnNull()
    }
    MediaMeta.reelItemMedia.implement {
        returnValue(param(0).cast(graph.reelItemClass.descriptor).field(graph.reelItemMediaField))
    }
    MediaMeta.storyOwnerReelItem.implement {
        returnValue(param(0).cast(graph.storyActionSheet.descriptor).fieldOfType("com.instagram.model.reels.ReelItem"))
    }
    MediaMeta.storyOwnerContext.implement {
        returnValue(param(0).cast(graph.storyActionSheet.descriptor).fieldOfType(Type.Activity))
    }
}
