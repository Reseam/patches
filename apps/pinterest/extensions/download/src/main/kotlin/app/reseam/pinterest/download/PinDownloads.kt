// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PinDownloads")

package app.reseam.pinterest.download

import android.app.Activity
import android.app.Application
import android.app.Dialog
import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import app.reseam.bundle.MediaDownload
import app.reseam.bundle.MediaKind
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.SaveResult
import app.reseam.bundle.openHttp
import app.reseam.bundle.resumedActivity
import app.reseam.bundle.saveInBackground
import app.reseam.bundle.saveMediaNow
import app.reseam.bundle.trackResumedActivity
import app.reseam.pinterest.refs.carousel
import app.reseam.pinterest.refs.carouselSlots
import app.reseam.pinterest.refs.id
import app.reseam.pinterest.refs.imageUrl
import app.reseam.pinterest.refs.imageWidth
import app.reseam.pinterest.refs.images
import app.reseam.pinterest.refs.slotImages
import app.reseam.pinterest.refs.slotVideos
import app.reseam.pinterest.refs.story
import app.reseam.pinterest.refs.storyBlockImage
import app.reseam.pinterest.refs.storyBlockVideo
import app.reseam.pinterest.refs.storyBlocks
import app.reseam.pinterest.refs.storyImages
import app.reseam.pinterest.refs.storyPages
import app.reseam.pinterest.refs.storyPagesPreview
import app.reseam.pinterest.refs.storyVideos
import app.reseam.pinterest.refs.videoBitrate
import app.reseam.pinterest.refs.videoList
import app.reseam.pinterest.refs.videoUrl
import app.reseam.pinterest.refs.videos
import app.reseam.pinterest.settings.DownloadSettings
import app.reseam.pinterest.settings.PinterestStrings
import app.reseam.runtime.Export

private const val ORIGINAL_SIZE = "orig"

// Pinterest's CDN keeps each image's original under the path of its sized copies.
private val sizedImage = Regex("""(https://i\.pinimg\.com/)(?!originals/)[^/]+(/.+)""")

internal lateinit var app: Context

internal class Media(val url: String, val video: Boolean)

@Export
fun init(application: Application) {
    app = application
    trackResumedActivity(application)
}

@Export
fun withDownload(actions: List<Any?>, download: Any, copyLink: Any): List<Any?> =
    if (download in actions) actions
    else actions.toMutableList().apply { add(indexOf(copyLink).takeIf { it >= 0 }?.inc() ?: size, download) }

@Export
fun save(pin: Any) {
    val media = media(pin)
    val activity = resumedActivity()
    if (media.size < 2 || activity == null || !DownloadSettings.askWhichMedia.value) app.saveInBackground { files(pin, media) }
    else choose(activity, files(pin, media))
}

private fun choose(activity: Activity, files: List<PinFile>) {
    val ui = ReseamPatches.bundle().ui(activity)
    val list = ui.itemGroup()
    var dialog: Dialog? = null
    files.forEachIndexed { index, file ->
        val title = if (file.media.video) PinterestStrings.saveMediaVideo(index + 1) else PinterestStrings.saveMediaImage(index + 1)
        list.add(
            ui.listItem(title).onClick {
                dialog?.dismiss()
                app.saveInBackground { listOf(file) }
            },
        )
    }
    dialog = ui.dialog()
        .title(PinterestStrings.saveMediaChoose)
        .view(list)
        .dismissAction(activity.getString(android.R.string.cancel))
        .action(PinterestStrings.saveMediaAll) { app.saveInBackground { files } }
        .show()
}

internal class PinFile(val media: Media, private val name: String) : MediaDownload {
    override fun save(context: Context): SaveResult = context.save(media.original(), name)
}

internal fun files(pin: Any): List<PinFile> = files(pin, media(pin))

// Each file keeps its position in the pin, so saving one item names it the same as saving all.
private fun files(pin: Any, media: List<Media>): List<PinFile> =
    media.mapIndexed { index, item -> PinFile(item, fileName(pin, extension(item.url), index.takeIf { media.size > 1 })) }

// Carousel slots come only in small sizes, so a sized image is swapped for its original when the CDN has one.
private fun Media.original(): Media {
    if (video) return this
    val match = sizedImage.matchEntire(url) ?: return this
    val original = match.groupValues[1] + "originals" + match.groupValues[2]
    return if (exists(original)) image(original) else this
}

private fun exists(url: String): Boolean =
    runCatching {
        openHttp(url) {
            requestMethod = "HEAD"
            connectTimeout = 10_000
            readTimeout = 10_000
            responseCode in 200..299
        }
    }.getOrDefault(false)

private fun Context.save(media: Media, name: String): SaveResult {
    val extension = extension(media.url)
    val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: "image/jpeg"
    return saveMediaNow(DownloadSettings.downloadFolder.value, media.url, name, mimeType, if (media.video) MediaKind.VIDEO else MediaKind.IMAGE)
}

private fun extension(url: String): String = Uri.parse(url).lastPathSegment?.substringAfterLast('.', "jpg") ?: "jpg"

private fun fileName(pin: Any, extension: String, page: Int?): String =
    "pinterest_${id(pin)}${page?.let { "_${it + 1}" }.orEmpty()}.$extension"

// A single image saves the pin's own original; several images or any video save each slot or story page.
private fun media(pin: Any): List<Media> =
    listOfNotNull(videoList(pin)?.let(::videos)?.let(::bestMp4)?.let(::video))
        .ifEmpty { carouselMedia(pin).takeIf { it.size > 1 }.orEmpty() }
        .ifEmpty { storyMedia(pin).takeIf { items -> items.size > 1 || items.any { it.video } }.orEmpty() }
        .ifEmpty { listOfNotNull(images(pin)?.let(::bestImage)?.let(::image)) }

private fun carouselMedia(pin: Any): List<Media> =
    carousel(pin)?.let(::carouselSlots).orEmpty().mapNotNull { slot ->
        slotVideos(slot)?.let(::videos)?.let(::bestMp4)?.let(::video) ?: slotImages(slot)?.let(::bestImage)?.let(::image)
    }

private fun storyMedia(pin: Any): List<Media> =
    story(pin)?.let { storyPages(it) ?: storyPagesPreview(it) }.orEmpty()
        .flatMap { storyBlocks(it).orEmpty() }
        .mapNotNull { block ->
            storyBlockVideo(block)?.let(::storyVideos)?.let(::bestMp4)?.let(::video)
                ?: storyBlockImage(block)?.let(::storyImages)?.let(::bestImage)?.let(::image)
        }

private fun video(url: String) = Media(url, video = true)

private fun image(url: String) = Media(url, video = false)

// Streaming-only variants (HLS) have no single file to save.
private fun bestMp4(variants: Map<String, Any>): String? =
    variants.values
        .filter { videoUrl(it)?.endsWith(".mp4") == true }
        .maxByOrNull { videoBitrate(it)?.toLong() ?: 0 }
        ?.let(::videoUrl)

private fun bestImage(sizes: Map<String, Any>): String? =
    (sizes[ORIGINAL_SIZE] ?: sizes.values.maxByOrNull { imageWidth(it) ?: 0.0 })?.let(::imageUrl)
