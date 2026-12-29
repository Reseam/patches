// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PostDownloads")

package app.reseam.facebook.download

import android.view.Menu
import android.view.View
import app.reseam.bundle.MediaDownload
import app.reseam.bundle.saveInBackground
import app.reseam.facebook.settings.DownloadSettings
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.runtime.Export
import com.facebook.graphql.model.GraphQLImage
import com.facebook.graphql.model.GraphQLMedia
import com.facebook.graphql.model.GraphQLStory
import com.facebook.graphql.model.GraphQLStoryAttachment
import com.facebook.graphql.modelutil.BaseModelWithTree

// GraphQL models key their fields by the field name's hash, and types by the first four bytes of the type name's MD5.
private val ATTACHED_STORY = "attached_story".hashCode()
private val ATTACHMENTS = "attachments".hashCode()
private val SUBATTACHMENTS = "subattachments".hashCode()
private val ALL_SUBATTACHMENTS = "all_subattachments".hashCode()
private val COUNT = "count".hashCode()
private val MEDIA = "media".hashCode()
private val WIDTH = "width".hashCode()
private val HEIGHT = "height".hashCode()
private val PLAYABLE_URL_HD = "playable_url_quality_hd".hashCode()
private val PLAYABLE_URL = "playable_url".hashCode()
private val PLAYLIST = "playlist".hashCode()
private val IMAGES = listOf("imageHigh", "imageLargeAspect", "imageFlexible", "image").map(String::hashCode)
internal val ID = "id".hashCode()
internal val URI = "uri".hashCode()
private const val STORY_TYPE = -541423194
private const val ATTACHMENT_TYPE = 23431254
private const val MEDIA_TYPE = 995505444
private const val IMAGE_TYPE = -1101815724

/** Adds Download to the menu of a post with photos or videos. */
@Export
fun addRow(menu: Menu, view: View, unit: Any?, icon: Int) {
    if (!DownloadSettings.downloadVideos.value || unit !is GraphQLStory) return
    // A shared post keeps its media in the story it shares.
    val attachments =
        generateSequence(unit) { it.model(ATTACHED_STORY, STORY_TYPE) }
            .map { it.attachments(ATTACHMENTS) }
            .firstOrNull { it.flatMap(::media).isNotEmpty() } ?: return
    menu.add(FacebookStrings.download).setIcon(icon).setOnMenuItemClickListener {
        val media = attachments.flatMap(::media)
        val files = media.mapNotNull(::mediaDownload)
        view.context.saveInBackground(count = maxOf(media.size, attachments.sumOf(::albumSize))) { files }
        true
    }
}

private inline fun <reified T : BaseModelWithTree> BaseModelWithTree.model(key: Int, type: Int): T? =
    getCachedModel(key, T::class.java, type) as T?

private fun BaseModelWithTree.attachments(key: Int): List<GraphQLStoryAttachment> =
    getCachedModelList(key, GraphQLStoryAttachment::class.java, ATTACHMENT_TYPE).filterIsInstance<GraphQLStoryAttachment>()

private fun media(attachment: GraphQLStoryAttachment): List<GraphQLMedia> =
    attachment.attachments(SUBATTACHMENTS).ifEmpty { listOf(attachment) }
        .mapNotNull { it.model<GraphQLMedia>(MEDIA, MEDIA_TYPE) }
        .filter { it.typeName == "Photo" || it.typeName == "Video" }

/** How many files an album has; the feed gets only its first ones. */
private fun albumSize(attachment: GraphQLStoryAttachment): Int =
    if (attachment.isValidGraphServicesJNIModel) attachment.getTree(ALL_SUBATTACHMENTS)?.getIntValue(COUNT) ?: 0 else 0

private fun mediaDownload(media: GraphQLMedia): MediaDownload? {
    val id = media.getCachedString(ID)
    if (media.typeName == "Video") {
        val files = listOf(media.getCachedString(PLAYABLE_URL_HD), media.getCachedString(PLAYABLE_URL))
        return videoDownload(id, files, media.getCachedString(PLAYLIST))
    }
    return IMAGES.mapNotNull { media.model<GraphQLImage>(it, IMAGE_TYPE) }
        .maxByOrNull { it.getCachedInt(WIDTH) * it.getCachedInt(HEIGHT) }
        ?.getCachedString(URI)
        ?.let { PhotoDownload(id, it) }
}
