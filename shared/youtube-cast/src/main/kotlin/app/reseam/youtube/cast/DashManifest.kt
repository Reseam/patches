// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

import java.util.Locale

/** An on-demand DASH manifest of [streams], each found at its index; null when they hold no picture. */
internal fun dashManifest(streams: List<MediaStream>, length: Long): String? {
    val (pictures, sounds) = streams.withIndex().partition { it.value.isPicture }
    if (pictures.isEmpty()) return null
    return """<?xml version="1.0" encoding="UTF-8"?>
<MPD xmlns="urn:mpeg:dash:schema:mpd:2011" profiles="urn:mpeg:dash:profile:isoff-on-demand:2011" type="static" mediaPresentationDuration="PT${seconds(length)}S" minBufferTime="PT2S">
<Period>
${adaptationSet(pictures)}${adaptationSet(sounds)}</Period>
</MPD>
"""
}

private fun seconds(milliseconds: Long): String = String.format(Locale.ROOT, "%.3f", milliseconds / 1000.0)

private fun adaptationSet(streams: List<IndexedValue<MediaStream>>): String {
    val container = streams.firstOrNull()?.value?.container ?: return ""
    return """<AdaptationSet contentType="${container.substringBefore('/')}" mimeType="$container" subsegmentAlignment="true" subsegmentStartsWithSAP="1">
${streams.joinToString("") { (index, stream) -> representation(index, stream) }}</AdaptationSet>
"""
}

private fun representation(index: Int, stream: MediaStream): String {
    val format =
        if (stream.isPicture) """width="${stream.width}" height="${stream.height}" frameRate="${stream.frameRate}""""
        else """audioSamplingRate="${stream.sampleRate}""""
    val channels =
        if (stream.isPicture) ""
        else """<AudioChannelConfiguration schemeIdUri="urn:mpeg:dash:23003:3:audio_channel_configuration:2011" value="${stream.channels}"/>"""
    return """<Representation id="$index" bandwidth="${stream.bitrate}" codecs="${stream.codecs}" $format>$channels<BaseURL>$index</BaseURL>
<SegmentBase indexRange="${stream.index.first}-${stream.index.last}"><Initialization range="${stream.header.first}-${stream.header.last}"/></SegmentBase></Representation>
"""
}
