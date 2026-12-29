// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.savetodevice

import app.reseam.savetodevice.Chunk
import app.reseam.savetodevice.Node
import app.reseam.savetodevice.Run
import app.reseam.savetodevice.Sample
import app.reseam.savetodevice.Track
import app.reseam.savetodevice.UnsupportedFormatException
import app.reseam.savetodevice.container
import app.reseam.savetodevice.serialize
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToLong

private const val VP9 = "V_VP9"
private const val OPUS = "A_OPUS"
private const val OPUS_RATE = 48_000L
private const val NANOS = 1_000_000_000L
private const val MOVIE_TIMESCALE = 1000

// tkhd flags: track enabled, used in the presentation.
private const val TRACK_FLAGS = 0x3

// ISO 639-2 "und", packed as three 5-bit letters.
private const val UNDETERMINED = 0x55C4

private val IDENTITY_MATRIX =
    ByteBuffer.allocate(36).putInt(0x10000).putInt(0).putInt(0).putInt(0).putInt(0x10000).putInt(0).putInt(0).putInt(0)
        .putInt(0x40000000).array()

// VP9 levels by their largest picture (luma samples) and luma sample rate, as vpcC numbers them.
private val VP9_LEVELS =
    listOf(
        Triple(10, 36_864L, 829_440L),
        Triple(11, 73_728L, 2_764_800L),
        Triple(20, 122_880L, 4_608_000L),
        Triple(21, 245_760L, 9_216_000L),
        Triple(30, 552_960L, 20_736_000L),
        Triple(31, 983_040L, 36_864_000L),
        Triple(40, 2_228_224L, 83_558_400L),
        Triple(41, 2_228_224L, 160_432_128L),
        Triple(50, 8_912_896L, 188_006_400L),
        Triple(51, 8_912_896L, 376_012_800L),
        Triple(52, 8_912_896L, 752_025_600L),
        Triple(60, 35_651_584L, 1_069_547_520L),
        Triple(61, 35_651_584L, 2_139_095_040L),
        Triple(62, 35_651_584L, 4_278_190_080L),
    )

/** The track of a WebM stream as an MP4 track: VP9 video or Opus audio, each frame a sample, each cluster a chunk. */
internal fun webmTrack(stream: CachedStream): Track {
    val source = WebmSource(stream)
    val clusters = source.clusters.map(source::frames).filter { it.isNotEmpty() }
    val frames = clusters.flatten()
    if (frames.isEmpty()) throw IOException("A stream has no frames")
    val audio = source.codec == OPUS
    val timescale = if (audio) OPUS_RATE else NANOS / source.timecodeScale
    val times = frames.map { (it.time * source.timecodeScale.toDouble() * timescale / NANOS).roundToLong() }
    val durations = times.zipWithNext { time, next -> next - time }.let { it + (it.lastOrNull() ?: 0L) }
    if (durations.any { it < 0 }) throw IOException("Frames out of order")
    val entry =
        when (source.codec) {
            VP9 -> {
                val video = source.videoSettings ?: throw IOException("No video settings")
                val first = frames.first()
                val frameRate = frames.size * timescale.toDouble() / maxOf(durations.sum(), 1L)
                vp09(video, stream.read(first.position, first.size), frameRate)
            }
            OPUS -> opus(source.codecPrivate ?: throw IOException("No Opus header"))
            else -> throw UnsupportedFormatException("No container for ${source.codec}")
        }
    val track = Track(stream, trak(audio, timescale, entry, source.videoSettings), movieHeader())
    var index = 0
    for (cluster in clusters) {
        track.chunks += Chunk(track, cluster.map { Run(it.position, it.size.toLong()) }, cluster.size, times[index])
        for (frame in cluster) track.samples += Sample(frame.size, durations[index++], audio || frame.keyframe, 0)
    }
    return track
}

private fun trak(audio: Boolean, timescale: Long, entry: Node, video: WebmVideo?): Node {
    // version 0: flags, creation and modification times, track ID, reserved, duration, reserved, layer, alternate
    // group, volume, reserved, matrix, width and height in 16.16.
    val tkhd =
        ByteBuffer.allocate(84).putInt(TRACK_FLAGS).putInt(0).putInt(0).putInt(1).putInt(0).putInt(0).putLong(0)
            .putShort(0).putShort(0).putShort(if (audio) 0x100 else 0).putShort(0).put(IDENTITY_MATRIX)
            .putInt((video?.width ?: 0) shl 16).putInt((video?.height ?: 0) shl 16)
    // version 0: creation and modification times, timescale, duration, language, pre_defined.
    val mdhd = ByteBuffer.allocate(24).putInt(0).putInt(0).putInt(0).putInt(timescale.toInt()).putInt(0)
        .putShort(UNDETERMINED.toShort()).putShort(0)
    // pre_defined, handler type, reserved, empty name.
    val hdlr = ByteBuffer.allocate(25).putInt(0).putInt(0).put((if (audio) "soun" else "vide").toByteArray())
    // vmhd has flags 1; smhd is all zeros.
    val mediaHeader = if (audio) Node("smhd", ByteArray(8)) else Node("vmhd", ByteBuffer.allocate(12).putInt(1).array())
    // One self-contained data reference (url flags 1).
    val dref = Node("dref", ByteBuffer.allocate(8).putInt(0).putInt(1).array() + serialize(Node("url ", byteArrayOf(0, 0, 0, 1))))
    val stsd = Node("stsd", ByteBuffer.allocate(8).putInt(0).putInt(1).array() + serialize(entry))
    val minf = container("minf", listOf(mediaHeader, container("dinf", listOf(dref)), container("stbl", listOf(stsd))))
    val mdia = container("mdia", listOf(Node("mdhd", mdhd.array()), Node("hdlr", hdlr.array()), minf))
    return container("trak", listOf(Node("tkhd", tkhd.array()), mdia))
}

// version 0: creation and modification times, timescale, duration, rate, volume, reserved, matrix, pre_defined,
// next track ID.
private fun movieHeader(): ByteArray =
    ByteBuffer.allocate(100).putInt(0).putInt(0).putInt(0).putInt(MOVIE_TIMESCALE).putInt(0).putInt(0x10000)
        .putShort(0x100).put(ByteArray(10)).put(IDENTITY_MATRIX).put(ByteArray(24)).putInt(0).array()

// A VisualSampleEntry with the VP codec configuration (vpcC version 1) read from the first keyframe's header.
private fun vp09(video: WebmVideo, keyframe: ByteArray, frameRate: Double): Node {
    val config = Vp9Config.of(keyframe)
    val pictureSize = video.width.toLong() * video.height
    val sampleRate = pictureSize * frameRate
    val level = VP9_LEVELS.firstOrNull { (_, size, rate) -> pictureSize <= size && sampleRate <= rate }?.first ?: VP9_LEVELS.last().first
    val vpcC =
        ByteBuffer.allocate(12).putInt(1 shl 24).put(config.profile.toByte()).put(level.toByte())
            .put((config.bitDepth shl 4 or (config.chromaSubsampling shl 1) or (if (config.fullRange) 1 else 0)).toByte())
            .put(video.primaries.toByte()).put(video.transfer.toByte()).put(video.matrix.toByte()).putShort(0)
    // reserved, data reference index, pre_defined and reserved, size, 72 dpi both ways, reserved, frame count,
    // compressor name, depth, pre_defined -1.
    val entry =
        ByteBuffer.allocate(78).put(ByteArray(6)).putShort(1).put(ByteArray(16)).putShort(video.width.toShort())
            .putShort(video.height.toShort()).putInt(0x480000).putInt(0x480000).putInt(0).putShort(1).put(ByteArray(32))
            .putShort(0x18).putShort(-1)
    return Node("vp09", entry.array() + serialize(Node("vpcC", vpcC.array())))
}

private class Vp9Config(val profile: Int, val bitDepth: Int, val chromaSubsampling: Int, val fullRange: Boolean) {
    companion object {
        private const val SYNC_CODE = 0x498342
        private const val SRGB = 7

        // vpcC chroma subsampling: 4:2:0 at the luma sample's position, 4:2:2, 4:4:4.
        private const val CHROMA_420 = 1
        private const val CHROMA_422 = 2
        private const val CHROMA_444 = 3

        // The uncompressed header of a VP9 keyframe up to its color config.
        fun of(frame: ByteArray): Vp9Config {
            val bits = Bits(frame)
            if (bits.read(2) != 2) throw IOException("Not a VP9 frame")
            val profile = bits.read(1) or (bits.read(1) shl 1)
            if (profile == 3) bits.read(1)
            // show_existing_frame, then frame_type 0 for a keyframe.
            if (bits.read(1) != 0 || bits.read(1) != 0) throw IOException("The first VP9 frame is not a keyframe")
            bits.read(2)
            if (bits.read(24) != SYNC_CODE) throw IOException("No VP9 sync code")
            val bitDepth = if (profile >= 2) (if (bits.read(1) == 1) 12 else 10) else 8
            val odd = profile == 1 || profile == 3
            if (bits.read(3) == SRGB) return Vp9Config(profile, bitDepth, CHROMA_444, fullRange = true)
            val fullRange = bits.read(1) == 1
            val chroma =
                if (!odd) CHROMA_420
                else when (bits.read(1) to bits.read(1)) {
                    1 to 1 -> CHROMA_420
                    1 to 0 -> CHROMA_422
                    else -> CHROMA_444
                }
            return Vp9Config(profile, bitDepth, chroma, fullRange)
        }
    }
}

private class Bits(private val bytes: ByteArray) {
    private var position = 0

    fun read(count: Int): Int =
        (0 until count).fold(0) { value, _ ->
            val bit = (bytes[position / 8].toInt() shr (7 - position % 8)) and 1
            position++
            value shl 1 or bit
        }
}

// An AudioSampleEntry with the Opus specific box, its fields taken from the little-endian OpusHead: version,
// channels, pre-skip, input sample rate, output gain, mapping family, then any channel mapping table.
private fun opus(head: ByteArray): Node {
    if (head.size < 19 || String(head, 0, 8, Charsets.US_ASCII) != "OpusHead") throw IOException("Not an Opus header")
    val fields = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN)
    val channels = head[9]
    val dOps =
        ByteBuffer.allocate(11 + head.size - 19).put(0).put(channels).putShort(fields.getShort(10)).putInt(fields.getInt(12))
            .putShort(fields.getShort(16)).put(head[18]).put(head, 19, head.size - 19)
    // reserved, data reference index, reserved, channel count, sample size, pre_defined, reserved, rate in 16.16.
    val entry =
        ByteBuffer.allocate(28).put(ByteArray(6)).putShort(1).putLong(0).putShort(channels.toShort()).putShort(16)
            .putShort(0).putShort(0).putInt((OPUS_RATE shl 16).toInt())
    return Node("Opus", entry.array() + serialize(Node("dOps", dOps.array())))
}
