// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PostImageViewer")

package app.reseam.youtube.misc

import app.reseam.runtime.Export
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtube.core.bytes
import app.reseam.youtube.litho.Filter
import app.reseam.youtube.settings.AppearanceSettings

private const val IMAGE_SOURCES = 1
private const val SOURCE_URL = 1
private const val IMAGE_POST = 24
private const val IMAGE_TAP = 30
private const val INNERTUBE_COMMAND = 169495254
private const val IMAGE_OPENS_VIEWER = 31

// Our own fields in the command that saves an image, which make it open the images instead.
private const val VIEWER_IMAGE = 1000
private const val VIEWER_START = 1001

private val imageSize = Regex("=[^/=]*$")
private const val VIEWER_SIZE = "=s2048"

/** Images on a channel's Posts tab open in the viewer. Feeds give each image a command that opens the post, which wins. */
@Export
class PostImageViewerFilter : Filter() {
    init {
        listOf("images_post_root", "images_post_root_slim", "images_post_slim", "images_post_responsive_root").forEach { addTreeRewrite(it, ::withViewer) }
        addTreeRewrite("lockup", ::withOwnViewer)
    }
}

@Export
fun openImages(command: ByteArray): Boolean {
    val fields = Proto.bytes(command, Endpoints.SAVE_IMAGE)?.let(Proto::fields) ?: return false
    val images = fields.filter { it.number == VIEWER_IMAGE }.map { it.string() }.ifEmpty { return false }
    val activity = YouTubeContext.mainActivity ?: return false
    ImageViewer(activity, images, fields.first { it.number == VIEWER_START }.varint.toInt()).show()
    return true
}

private fun withViewer(tree: ByteArray): ByteArray =
    rewriteImages(tree) { Proto.replace(it, mapOf(IMAGE_TAP to null, IMAGE_OPENS_VIEWER to null)) + Proto.Writer().number(IMAGE_OPENS_VIEWER, 1).toByteArray() }

/** The new cards have no viewer, so their images open in ours. */
private fun withOwnViewer(tree: ByteArray): ByteArray {
    val images = mutableListOf<String>()
    rewriteImages(tree) { image -> image.also { viewerUrl(it)?.let(images::add) } }
    return rewriteImages(tree) { image ->
        val url = viewerUrl(image) ?: return@rewriteImages image
        val viewer = Proto.Writer().number(VIEWER_START, images.indexOf(url).toLong())
        images.forEach { viewer.string(VIEWER_IMAGE, it) }
        ProtoTree.rewriteAt(image, listOf(IMAGE_TAP, INNERTUBE_COMMAND)) {
            Proto.replace(it, mapOf(Endpoints.BROWSE to null, Endpoints.SAVE_IMAGE to viewer.toByteArray()))
        }
    }
}

private fun rewriteImages(tree: ByteArray, rewrite: (ByteArray) -> ByteArray): ByteArray {
    if (!AppearanceSettings.openPostImagesFullscreen.value) return tree
    return ProtoTree.rewriteDeep(tree) { _, value ->
        value.takeIf { Proto.fieldsOrNull(it)?.run { bytes(IMAGE_POST) != null && bytes(IMAGE_TAP) != null } == true }?.let(rewrite)
    }
}

private fun viewerUrl(image: ByteArray): String? =
    Proto.bytes(image, IMAGE_SOURCES)?.let { Proto.string(it, SOURCE_URL) }?.replace(imageSize, VIEWER_SIZE)
