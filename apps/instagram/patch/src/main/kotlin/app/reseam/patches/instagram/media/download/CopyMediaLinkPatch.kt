// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.media.download

import app.reseam.instagram.download.bindings.MediaLinks
import app.reseam.instagram.settings.DownloadSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.FRAGMENT_ACTIVITY
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.MEDIA_OPTION
import app.reseam.patches.instagram.core.drawableId
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.mediaModel
import app.reseam.patches.instagram.internal.InstagramMediaGraph
import app.reseam.patches.instagram.refs.mediaRefs

// Instagram declares this option and never offers it.
private const val COPY_MEDIA_LINK = "VIEW_ORIGINAL"

val copyMediaLink = patch(InstagramPatchStrings.copyMediaLink) {
    description(InstagramPatchStrings.copyMediaLinkDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(mediaRefs, downloadMedia)
    settings(instagramSettings, section(InstagramSettingsPages.Media, InstagramStrings.sectionDownloads, DownloadSettings.copyMediaLink))

    execute {
        val graph = InstagramMediaGraph
        val label = resources.addString("reseam_copy_media_link", "Copy media link")?.toInt() ?: error("Could not add copy link label")
        val icon = drawableId("instagram_link_pano_outline_24")

        gate(DownloadSettings.copyMediaLink) {
            graph.feedMenuAppendRow.after { addFeedMenuRow(COPY_MEDIA_LINK, label, MediaLinks.copyLinkLabel()) }
            graph.feedSimplifiedAllowedOptions.after { allowFeedMenuRow(COPY_MEDIA_LINK) }
            feedMenuRowIcon.after {
                whenEqual(param(0).fieldOfType(MEDIA_OPTION), enumValue(MEDIA_OPTION, COPY_MEDIA_LINK)) { returnValue(int(icon)) }
            }
            graph.feedClickHandler.before {
                whenEqual(param(0), enumValue(MEDIA_OPTION, COPY_MEDIA_LINK)) {
                    MediaLinks.copyLink(call(graph.feedMediaGetter, thisObject), thisObject.field(graph.feedCarouselIndex), thisObject.fieldOfType(FRAGMENT_ACTIVITY))
                    returnVoid()
                }
            }
            // A second Download row is refused before it gets here, so this row comes once too.
            reelsRowAdded.after {
                whenEqual(param(1), enumValue(MEDIA_OPTION, DOWNLOAD)) {
                    val click = MediaLinks.copyLinkClick(
                        call(graph.reelsMediaGetter, thisObject),
                        thisObject.fieldOfType(graph.shownSlide.owner).field(graph.shownSlide),
                        param(0),
                    )
                    param(2).call(menuAddRow, param(0), click, MediaLinks.copyLinkLabel(), int(icon))
                }
            }
        }
    }
}

private val reelsRowAdded = InstagramMediaGraph.reelsRowAdder.point { invokeVirtual { hasParam(MEDIA_OPTION); paramCount(6) } }

private val feedMenuRowIcon = method("feedMenuRowIcon") {
    inClass(klass(InstagramMediaGraph.feedSimplifiedMenu.owner))
    params(InstagramMediaGraph.feedMenuRow.descriptor)
    returns(Type.Int)
}

private val feedMenuList = method("feedMenuList") {
    inClass(klass(InstagramMediaGraph.feedSimplifiedMenu.owner))
    calledBy(InstagramMediaGraph.feedSimplifiedMenu)
    returns(Type.Void)
    hasParam(mediaModel.descriptor)
    hasParam(Type.View)
    hasParam(Type.List)
}

private val menuAddRow = method("menuAddRow") {
    inClass(klass(InstagramMediaGraph.reelsRowAdder.parameterTypes[2]))
    calledBy(feedMenuList)
    returns(Type.Void)
    params(Type.Context, "android.view.View\$OnClickListener", Type.String, Type.Int)
}
