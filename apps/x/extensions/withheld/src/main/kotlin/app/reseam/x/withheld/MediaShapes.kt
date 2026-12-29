// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.withheld

import app.reseam.bundle.jsonObject
import org.json.JSONObject

internal object MediaShapes {
    fun mediaEntities(status: FxStatus): List<JSONObject> {
        val link = status.facets(FacetType.Media).firstOrNull()
        return status.media.mapIndexed { index, media ->
            val kind = if (media is FxMedia.Photo) "photo" else "video"
            jsonObject(
                "id_str" to media.id,
                "url" to link?.original.orEmpty(),
                "display_url" to link?.display.orEmpty(),
                "expanded_url" to "${status.url}/$kind/${index + 1}",
                "indices" to (link?.indices ?: listOf(status.displayEnd, status.displayEnd)),
                "additional_media_info" to jsonObject("monetizable" to false),
                "features" to jsonObject(),
                "media_results" to jsonObject(
                    "id" to relayId("ApiMediaResults", media.id),
                    "result" to apiMedia(media),
                ),
            )
        }
    }

    private fun apiMedia(media: FxMedia): JSONObject =
        jsonObject(
            "__typename" to "ApiMedia",
            "id" to relayId("ApiMedia", media.id),
            "media_id" to media.id,
            "media_availability_v2" to jsonObject("status" to "Available"),
            "allow_download_status" to jsonObject("allow_download" to true),
            "media_info" to mediaInfo(media),
        )

    private fun mediaInfo(media: FxMedia): JSONObject =
        when (media) {
            is FxMedia.Photo -> jsonObject(
                "__typename" to "ApiImage",
                "alt_text" to media.altText,
                *originalImage(media.url, media.width, media.height),
            )
            is FxMedia.Video -> jsonObject(
                "__typename" to if (media.isGif) "ApiGif" else "ApiVideo",
                "alt_text" to media.altText,
                "aspect_ratio" to aspectRatio(media.width, media.height),
                "duration_millis" to media.durationMs,
                "preview_image" to jsonObject(*originalImage(media.thumbnailUrl, media.width, media.height)),
                "variants" to media.variants.map(::variant),
            )
        }

    private fun variant(variant: FxVariant): JSONObject =
        jsonObject(
            "url" to variant.url,
            "bit_rate" to variant.bitrate,
            "content_type" to when (variant.format) {
                VideoFormat.Mp4 -> "video/mp4"
                VideoFormat.Hls -> "application/x-mpegURL"
            },
        )

    private fun originalImage(url: String, width: Int, height: Int): Array<Pair<String, Any>> =
        arrayOf("original_img_url" to url, "original_img_width" to width, "original_img_height" to height)

    private fun aspectRatio(width: Int, height: Int): JSONObject {
        val divisor = gcd(width, height).coerceAtLeast(1)
        return jsonObject("numerator" to width / divisor, "denominator" to height / divisor)
    }

    private tailrec fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
}
