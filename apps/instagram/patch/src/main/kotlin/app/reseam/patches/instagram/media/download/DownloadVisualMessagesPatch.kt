// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.media.download

import app.reseam.instagram.download.bindings.VisualMessages
import app.reseam.instagram.settings.DownloadSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.FUNCTION0
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.drawableId
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.mediaModel
import app.reseam.patches.instagram.core.resourceId
import app.reseam.patches.instagram.refs.mediaRefs

private const val VIEWER = "instagram.features.direct.visual.internal.DirectVisualMessageViewerController"

val downloadVisualMessages = patch(InstagramPatchStrings.downloadVisualMessages) {
    description(InstagramPatchStrings.downloadVisualMessagesDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(mediaRefs, downloadMedia)
    settings(instagramSettings, section(InstagramSettingsPages.Media, InstagramStrings.sectionDownloads, DownloadSettings.visualMessages))

    execute {
        val headerId = resourceId("id", "viewer_info_header")
        val icon = drawableId("instagram_download_outline_24")

        VisualMessages.createButton.implement {
            returnValue(call(viewerButton, param(0), param(1), param(2).cast(FUNCTION0), param(3), int(icon)))
        }
        VisualMessages.shownMedia.implement {
            val message = call(shownMessage, param(0).cast(VIEWER))
            whenNotNull(message) { returnValue(message.fieldOfType(mediaModel.descriptor)) }
            returnNull()
        }
        gate(DownloadSettings.visualMessages) {
            method("visualMessageViewerCreated") { name("onViewCreated"); literals(headerId) }.after {
                val controller = thisObject.fieldOfType(VIEWER)
                VisualMessages.addDownloadButton(
                    controller,
                    controller.field(viewer.field("replyComposer")).cast("android.view.ViewGroup"),
                    controller.field(viewer.field("textSendButton")),
                )
            }
        }
    }
}

private val viewer = klass(VIEWER)

private val viewerButton = method("visualMessageViewerButton") {
    inClass(viewer)
    returns("com.instagram.common.ui.base.IgSimpleImageView")
}

private val visualMessage = klass("visualMessage") {
    hasInstanceField("com.instagram.direct.visual.model.DirectVisualMessageItemModel\$MediaFields\$RemixMedia")
    hasInstanceField("com.instagram.model.mediatype.MediaType")
}

private val shownMessage = method("shownVisualMessage") {
    inClass(viewer)
    params(VIEWER)
    returns(visualMessage.descriptor)
}
