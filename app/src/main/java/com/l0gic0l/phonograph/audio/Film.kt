package com.l0gic0l.phonograph.audio

import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import com.l0gic0l.phonograph.core.RATE
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

/** Pictures in a second of a film, and the width and height of each. */
const val FRAMES = 25
const val SIDE = 720

/** Makes a video from a sound and the pictures that go with it. */
fun interface Filmer {
    /** Not for the main thread. [picture] gives the colors of picture n, row by row. Tells [onFar] from 0 to 1 how far it is. */
    suspend fun film(to: File, sound: ShortArray, picture: (Int) -> IntArray, onFar: (Float) -> Unit)
}

/** Writes MP4 files with H.264 and AAC, which every phone can write and every app takes. */
class PhoneFilm : Filmer {
    private class Packet(val bytes: ByteArray, val at: Long, val flags: Int)

    override suspend fun film(to: File, sound: ShortArray, picture: (Int) -> IntArray, onFar: (Float) -> Unit) {
        var done = false
        try {
            val (voice, packets) = pack(sound)
            write(to, voice, packets, (sound.size.toLong() * FRAMES / RATE).toInt().coerceAtLeast(1), picture, onFar)
            done = true
            Log.i("Needle", "A video of ${to.length()} bytes")
        } catch (e: CancellationException) {
            // Java counts it among the wrong states below.
            throw e
        } catch (e: IllegalStateException) {
            Log.w("Needle", "No video", e)
            throw IOException("This phone could not make the video", e)
        } catch (e: IllegalArgumentException) {
            Log.w("Needle", "No video", e)
            throw IOException("This phone could not make the video", e)
        } finally {
            if (!done) to.delete()
        }
    }

    /** The whole sound as AAC; a minute of it is less than a megabyte. */
    private suspend fun pack(sound: ShortArray): Pair<MediaFormat, List<Packet>> {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, RATE, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 96_000)
        }
        val out = ArrayList<Packet>()
        var fed = 0
        val made = encode(format, { i, codec ->
            val room = codec.getInputBuffer(i)!!.apply { clear() }.order(ByteOrder.nativeOrder())
            val n = minOf(room.remaining() / 2, sound.size - fed)
            room.asShortBuffer().put(sound, fed, n)
            val at = fed * 1_000_000L / RATE
            fed += n
            codec.queueInputBuffer(i, 0, n * 2, at, if (fed == sound.size) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0)
            fed == sound.size
        }, {}) { bytes, info -> out += Packet(ByteArray(info.size).also { bytes.get(it) }, info.presentationTimeUs, info.flags) }
        return made to out
    }

    private suspend fun write(to: File, voice: MediaFormat, packets: List<Packet>, count: Int, picture: (Int) -> IntArray, onFar: (Float) -> Unit) {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, SIDE, SIDE).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, 3_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, FRAMES)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
            setInteger(MediaFormat.KEY_COLOR_STANDARD, MediaFormat.COLOR_STANDARD_BT709)
            setInteger(MediaFormat.KEY_COLOR_RANGE, MediaFormat.COLOR_RANGE_LIMITED)
            setInteger(MediaFormat.KEY_COLOR_TRANSFER, MediaFormat.COLOR_TRANSFER_SDR_VIDEO)
        }
        val muxer = MediaMuxer(to.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var started = false
        try {
            var film = 0
            var track = 0
            var said = 0
            val info = MediaCodec.BufferInfo()
            // Sound and pictures of the same moment lie next to each other in the file.
            fun sayUpTo(time: Long) {
                while (said < packets.size && packets[said].at <= time) packets[said++].let { p -> info.set(0, p.bytes.size, p.at, p.flags); muxer.writeSampleData(track, ByteBuffer.wrap(p.bytes), info) }
            }
            var n = 0
            encode(format, { i, codec ->
                if (n < count) {
                    paint(picture(n), codec.getInputImage(i) ?: throw IllegalStateException("The encoder takes no pictures"))
                    codec.queueInputBuffer(i, 0, SIDE * SIDE * 3 / 2, n * 1_000_000L / FRAMES, 0)
                    n++
                    onFar(n.toFloat() / count)
                    false
                } else { codec.queueInputBuffer(i, 0, 0, n * 1_000_000L / FRAMES, MediaCodec.BUFFER_FLAG_END_OF_STREAM); true }
            }, { f -> film = muxer.addTrack(f); track = muxer.addTrack(voice); muxer.start(); started = true }) { bytes, of ->
                sayUpTo(of.presentationTimeUs)
                muxer.writeSampleData(film, bytes, of)
            }
            sayUpTo(Long.MAX_VALUE)
            muxer.stop()
            started = false
        } finally {
            // Without its end the file is of no use, and to stop then would only throw once more.
            if (started) runCatching { muxer.stop() }
            muxer.release()
        }
    }

    /** Runs an encoder until [feed] says that was all and everything has come [out]. Gives back what it says of its work, as [ready] gets it before the first piece. */
    private suspend fun encode(format: MediaFormat, feed: (Int, MediaCodec) -> Boolean, ready: (MediaFormat) -> Unit, out: (ByteBuffer, MediaCodec.BufferInfo) -> Unit): MediaFormat {
        val codec = MediaCodec.createEncoderByType(format.getString(MediaFormat.KEY_MIME)!!)
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            var made = format
            var fed = false
            val info = MediaCodec.BufferInfo()
            while (true) {
                coroutineContext.ensureActive()
                if (!fed) codec.dequeueInputBuffer(WAIT).takeIf { it >= 0 }?.let { fed = feed(it, codec) }
                while (true) {
                    val o = codec.dequeueOutputBuffer(info, if (fed) WAIT else 0)
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { made = codec.outputFormat; ready(made); continue }
                    if (o < 0) break
                    // The format has the setup already, so it is no piece of its own.
                    if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) out(codec.getOutputBuffer(o)!!.apply { position(info.offset).limit(info.offset + info.size) }, info)
                    codec.releaseOutputBuffer(o, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return made
                }
            }
        } finally {
            codec.release()
        }
    }

    private fun paint(colors: IntArray, image: Image) {
        val (y, u, v) = image.planes
        for (row in 0 until SIDE) {
            val at = row * y.rowStride
            for (x in 0 until SIDE) y.buffer.put(at + x * y.pixelStride, luma(colors[row * SIDE + x]))
        }
        for (row in 0 until SIDE / 2) for (x in 0 until SIDE / 2) {
            // One color for four points, the mean of two that lie across from each other.
            val a = colors[row * 2 * SIDE + x * 2]
            val b = colors[(row * 2 + 1) * SIDE + x * 2 + 1]
            u.buffer.put(row * u.rowStride + x * u.pixelStride, blue(a, b))
            v.buffer.put(row * v.rowStride + x * v.pixelStride, red(a, b))
        }
    }

    internal companion object {
        /** Microseconds to wait for the encoder. */
        private const val WAIT = 5_000L

        // Colors as television has them since high definition (BT.709), times 65536.
        fun luma(c: Int): Byte = ((((c shr 16 and 255) * 11_966 + (c shr 8 and 255) * 40_254 + (c and 255) * 4_064 + 32_768) shr 16) + 16).toByte()
        fun blue(a: Int, b: Int): Byte = (((-6_596 * sum(a, b, 16) - 22_189 * sum(a, b, 8) + 28_784 * sum(a, b, 0) + 65_536) shr 17) + 128).toByte()
        fun red(a: Int, b: Int): Byte = (((28_784 * sum(a, b, 16) - 26_145 * sum(a, b, 8) - 2_639 * sum(a, b, 0) + 65_536) shr 17) + 128).toByte()
        private fun sum(a: Int, b: Int, shift: Int) = (a shr shift and 255) + (b shr shift and 255)
    }
}
