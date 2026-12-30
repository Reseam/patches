// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.media.download

import app.reseam.instagram.download.bindings.FeedDownloadButton
import app.reseam.instagram.download.bindings.MediaDownloader
import app.reseam.instagram.settings.DownloadSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.returnType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.proto
import app.reseam.patch.reserveLocal
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.INTEGER
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.SCALE_TYPE
import app.reseam.patches.instagram.core.drawableId
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.lithoButtonStyle
import app.reseam.patches.instagram.core.lithoComponent
import app.reseam.patches.instagram.core.mediaModel
import app.reseam.patches.instagram.core.resourceId
import app.reseam.patches.instagram.internal.InstagramMediaGraph
import app.reseam.patches.instagram.refs.mediaRefs

private const val COLLECTION = "java.util.AbstractCollection"

// Litho reads a plain double as dp. Instagram's Save button is 44 dp wide.
private val BUTTON_SIZE = 44.0.toRawBits()

val feedDownloadButton = patch(InstagramPatchStrings.feedDownloadButton) {
    description(InstagramPatchStrings.feedDownloadButtonDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(mediaRefs, downloadMedia)
    settings(instagramSettings, section(InstagramSettingsPages.Media, InstagramStrings.sectionDownloads, DownloadSettings.feedButton))

    execute {
        val saveId = resourceId("id", "row_feed_button_save")
        val icon = drawableId("instagram_download_pano_outline_24")
        val actionRow = method("feedActionRow") { strings("onUfiVisible"); literals(saveId); returns(lithoComponent) }
        val saveCreated = actionRow.point("saveCreated") { literal(saveId) }
            .next { invokeDirect { name("<init>"); hasParam(SCALE_TYPE) } }
        val iconButton = saveCreated.callee()
        val iconField = klass(iconButton.owner).method("<init>").point { opcode(Opcode.IPUT) }
        val colorField = iconField.next { opcode(Opcode.IPUT) }.field("buttonColor")

        appEntry { FeedDownloadButton.trackActivity(application) }
        FeedDownloadButton.create.implement {
            val save = param(0).cast(iconButton.owner)
            val style = lithoButtonStyle(
                size = long(BUTTON_SIZE),
                label = MediaDownloader.downloadLabel(),
                key = string("reseam_download_button"),
                click = FeedDownloadButton.click(param(1)),
            )
            returnValue(
                newInstance(
                    iconButton.owner,
                    iconButton.proto,
                    save.fieldOfType(SCALE_TYPE),
                    style,
                    save.fieldOfType(INTEGER),
                    int(icon),
                    save.field(colorField),
                    save.fieldOfType(Type.Boolean),
                )
            )
        }
        FeedDownloadButton.postMedia.implement { returnValue(param(0).cast(post.descriptor).fieldOfType(mediaModel.descriptor)) }
        FeedDownloadButton.shownSlide.implement {
            val state = param(0).cast(post.descriptor).fieldOfType(InstagramMediaGraph.shownSlide.owner)
            returnValue(state.field(InstagramMediaGraph.shownSlide))
        }

        val shownPost = actionRow.reserveLocal("shownPost", Type.Object)
        actionRow.point { checkCast(post.descriptor) }.captureAs("post").after { local(shownPost).assign(capture("post")) }
        gate(DownloadSettings.feedButton) {
            saveCreated.next { invokeVirtual { owner(COLLECTION); name("add") } }
                .captureArgumentAs("buttons", 0)
                .captureArgumentAs("save", 1)
                .before {
                    val button = FeedDownloadButton.create(capture("save"), local(shownPost))
                    capture("buttons").callVirtual(COLLECTION, "add", proto(Type.Boolean, Type.Object), button)
                }
            // On some accounts the server picks another kind of action row for Home. No choice already means this one.
            actionRowChoice.after {
                whenNotNull(result) { returnValue(staticField(lithoActionRow)) }
            }
        }
    }
}

private val post = klass("actionRowPost") {
    hasInstanceField(mediaModel.descriptor)
    hasInstanceField(InstagramMediaGraph.shownSlide.owner)
    strings("MediaUfiUiState(mediaForActionHandler=")
}

private val actionRowChoice = method("actionRowChoice") {
    strings("view", "litho", "compose")
    params()
    custom { returnType != "V" }
}

private val lithoActionRow = actionRowChoice.point { string("litho") }.next { opcode(Opcode.SGET_OBJECT) }.field("lithoActionRow")
