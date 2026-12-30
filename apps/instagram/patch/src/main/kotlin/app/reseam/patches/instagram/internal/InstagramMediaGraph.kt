// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.internal

import app.reseam.patch.Type
import app.reseam.patch.bind
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.isSet
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.ref
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patches.instagram.core.EXTENDED_IMAGE_URL
import app.reseam.patches.instagram.core.IMAGE_INFO
import app.reseam.patches.instagram.core.MEDIA_OPTION
import app.reseam.patches.instagram.core.REELS_CONFIG
import app.reseam.patches.instagram.core.REEL_ITEM
import app.reseam.patches.instagram.core.mediaModel

/** How Instagram's media menus and story sheets are found, shared by the media patches. */
object InstagramMediaGraph {
    val feedMenuCreator = klass("feedMenuCreator") {
        strings("MediaOptionsOverflowMenuCreator")
    }

    val feedMenuRow = klass("feedMenuRow") {
        hasInstanceField(MEDIA_OPTION)
        hasInstanceField(Type.CharSequence)
        hasInstanceField(Type.Boolean)
        custom { instanceFields.size < 10 }
    }

    val feedMenuRowLabel = fieldTarget("feedMenuRowLabel") {
        feedMenuRow.classDef.instanceFields.single { it.fieldType == "Ljava/lang/CharSequence;" }.ref
    }

    val feedMenuAddItem = method("feedMenuAddItem") {
        inClass(feedMenuCreator)
        returns(Type.Void)
        hasParam(MEDIA_OPTION)
        hasParam(Type.Int)
    }

    val feedMenuAppendRow = method("feedMenuAppendRow") {
        inClass(feedMenuCreator)
        returns(Type.Void)
        hasParam(MEDIA_OPTION)
        hasParam(Type.CharSequence)
    }

    val feedClickHandler = method("feedClickHandler") {
        strings("MediaOptionsOverflowHelper")
        returns(Type.Void)
        params(MEDIA_OPTION)
    }

    val feedMediaGetter = method("feedMediaGetter") {
        inClass(klass(feedClickHandler.owner))
        returns(mediaModel.descriptor)
        params(feedClickHandler.owner)
        opcode(Opcode.IGET_OBJECT)
    }

    val feedCarouselIndex = fieldTarget("feedCarouselIndex") {
        feedClickHandler.method.instructions.firstNotNullOfOrNull { instruction ->
            instruction.fieldRef?.takeIf { instruction.opcode == Opcode.IGET && it.definingClass == feedClickHandler.owner && it.fieldType == Type.Int }
        } ?: error("Could not find the feed carousel index")
    }

    val shownSlide = method("permalinkRequest") { strings("media/%s/permalink/", "img_index") }
        .point { string("img_index") }
        .previous { field { type(Type.Int) } }
        .field("shownSlide")

    val feedSimplifiedMenu = method("feedSimplifiedMenu") {
        strings("SimplifiedMediaOverflowBottomSheet")
        returns(Type.Void)
        hasParam(mediaModel.descriptor)
        hasParam(Type.View)
    }

    val feedSimplifiedFilter = method("feedSimplifiedFilter") {
        calledBy(feedSimplifiedMenu)
        returns(Type.List)
        params(Type.List, Type.Boolean)
    }

    val feedSimplifiedAllowedOptions = method("feedSimplifiedAllowedOptions") {
        inClass(klass(feedSimplifiedFilter.owner))
        calledBy(feedSimplifiedFilter)
        returns(Type.List)
        params(Type.Boolean)
    }

    val reelsHelper = klass("reelsHelper") {
        strings("ClipsOrganicMoreOptionsHelper")
        hasInstanceField(REELS_CONFIG)
    }

    val reelsRowAdder = method("reelsRowAdder") {
        inClass(reelsHelper)
        returns(Type.Void)
        paramCount(4)
        param(0, Type.Context)
        param(1, MEDIA_OPTION)
    }

    val reelsClickHandler = method("reelsClickHandler") {
        inClass(reelsHelper)
        strings("clips_action_sheet")
        returns(Type.Void)
        param(0, MEDIA_OPTION)
    }

    val reelsMediaGetter = method("reelsMediaGetter") {
        inClass(reelsHelper)
        returns(mediaModel.descriptor)
        params(reelsHelper.descriptor)
    }

    val storyActionSheet = klass("storyActionSheet") {
        strings("archive_highlight_option", "copy_link_url", "delete_photo_title")
        hasInstanceField(REEL_ITEM)
    }

    val storyLabelArrays = methods("storyLabelArrays") {
        inClass(storyActionSheet)
        returns("java.lang.CharSequence[]")
        hasParam(storyActionSheet.descriptor)
    }

    val storyDispatchers = methods("storyDispatchers") {
        inClass(storyActionSheet)
        returns(Type.Void)
        hasParam(storyActionSheet.descriptor)
        hasParam(Type.CharSequence)
    }

    val imageInfo = bind("imageInfo") {
        fromClass(klass(IMAGE_INFO))
        member("candidates") {
            listGetter("image_versions2 candidates") {
                rankBy("extended image URLs") { callSitesFollowedByCast(EXTENDED_IMAGE_URL) }
            }
        }
    }

    val reelItemClass = klass(REEL_ITEM)

    val reelItemMediaField = fieldTarget("reelItemMediaField") {
        val mediaType = mediaModel.descriptor
        val candidates = reelItemClass.classDef.instanceFields.filter { it.fieldType == mediaType && AccessFlags.FINAL.isSet(it.accessFlags) }
        val field = candidates.singleOrNull()
            ?: error("Expected exactly one final $mediaType field on $REEL_ITEM, found ${candidates.size} (${candidates.joinToString { it.name }})")
        field.ref
    }
}
