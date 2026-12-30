// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PostImages")

package app.reseam.youtube.downloads

import android.net.Uri
import android.webkit.MimeTypeMap
import app.reseam.bundle.MediaKind
import app.reseam.bundle.openHttp
import app.reseam.bundle.saveMedia
import app.reseam.runtime.Export
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Menus
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.core.bytes
import app.reseam.youtube.litho.Filter
import app.reseam.youtube.settings.DownloadSettings
import app.reseam.youtube.settings.YouTubeStrings
import kotlin.concurrent.thread

private const val IMAGE_SOURCES = 1
private const val SOURCE_URL = 1
private const val IMAGE_POST = 24

private const val ORIGINAL_SIZE = "=s0"
private val imageSize = Regex("=s\\d+[^/]*$")
private const val FOLDER = "YouTube"

@Export
class PostImagesFilter : Filter() {
    init {
        listOf("images_post_root", "images_post_root_slim", "images_post_slim", "images_post_responsive_root").forEach { addTreeRewrite(it, ::withSaveItems) }
    }
}

// Saves the uploaded file, which the app's own save would decode and re-encode.
@Export
fun saveImage(command: ByteArray): Boolean {
    if (!DownloadSettings.savePostImages.value) return false
    val url = Proto.bytes(command, Endpoints.SAVE_IMAGE)?.let { Proto.string(it, Endpoints.SAVE_IMAGE_URL) } ?: return false
    val name = "youtube_${Uri.parse(url).lastPathSegment?.substringBefore('=')?.take(24)}"
    // Posts keep the format they were uploaded in, which only the server's answer tells.
    thread(name = "reseam-post-image") {
        val type = runCatching { openHttp(url) { requestMethod = "HEAD"; contentType } }.getOrNull() ?: "image/jpeg"
        val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(type) ?: "jpg"
        YouTubeContext.applicationContext.saveMedia(FOLDER, url, "$name.$extension", type, MediaKind.IMAGE)
    }
    return true
}

private fun withSaveItems(tree: ByteArray): ByteArray {
    if (!DownloadSettings.savePostImages.value) return tree
    val urls = imageUrls(tree).ifEmpty { return tree }
    val items =
        urls.mapIndexed { index, url ->
            val label = if (urls.size == 1) YouTubeStrings.savePostImage else YouTubeStrings.savePostImageNumbered(index + 1, urls.size)
            Proto.Writer().message(Menus.ITEMS, Proto.Writer().message(Menus.SERVICE_ITEM, saveItem(label, url))).toByteArray()
        }
    return ProtoTree.rewriteDeep(tree) { number, menu -> if (number == Menus.RENDERER) items.fold(menu, ByteArray::plus) else null }
}

private fun saveItem(label: String, url: String): Proto.Writer =
    Proto.Writer()
        .bytes(Menus.ITEM_TEXT, Menus.text(label))
        .bytes(Menus.ITEM_ICON, Menus.icon(ICON_OUTLINE_MOBILE_DOWNLOAD))
        .message(Menus.ITEM_COMMAND, Proto.Writer().message(Endpoints.SAVE_IMAGE, Proto.Writer().string(Endpoints.SAVE_IMAGE_URL, url.replace(imageSize, ORIGINAL_SIZE))))

private fun imageUrls(tree: ByteArray): List<String> =
    ProtoTree.messages(tree)
        .filter { it.fields.bytes(IMAGE_POST) != null }
        .mapNotNull { image -> image.fields.bytes(IMAGE_SOURCES)?.let { Proto.string(it, SOURCE_URL) } }
        .distinct()
        .toList()
