package com.l0gic0l.phonograph.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.l0gic0l.phonograph.core.RATE
import com.l0gic0l.phonograph.core.Resampler
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

/** The sound of a file, without its name's ending. [cut] says that there was more than was asked for. */
class Brought(val name: String, val samples: ShortArray, val cut: Boolean)

/** Reads the sound of a file from elsewhere on the phone. */
fun interface Loader {
    /** Not for the main thread. Gives back at most [seconds], and tells [onFar] from 0 to 1 how far it is. An [IOException] says for people what went wrong. */
    suspend fun load(from: Uri, seconds: Int, onFar: (Float) -> Unit): Brought
}

/** Uses whatever Android itself can play: MP3, M4A, Ogg, FLAC, WAV, and the sound of videos. */
class PhoneFiles(private val context: Context) : Loader {
    override suspend fun load(from: Uri, seconds: Int, onFar: (Float) -> Unit): Brought {
        // Other apps may only point to what they own, never to a path in this app's own folder.
        if (from.scheme != "content") throw IOException("This file cannot be opened")
        val name = nameOf(from)
        val source = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            source.setDataSource(context, from, null)
            val track = (0 until source.trackCount).firstOrNull { source.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/") } ?: throw IOException("There is no sound in this file")
            source.selectTrack(track)
            val format = source.getTrackFormat(track)
            val length = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) / 1e6 else 0.0
            val made = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!).also { codec = it }
            // Some files hold finer numbers, which the decoder is asked to round.
            format.setInteger(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
            made.configure(format, null, null, 0)
            made.start()
            val sound = decode(source, made, format, seconds, minOf(length, seconds.toDouble()), onFar)
            if (sound.isEmpty()) throw IOException("There is no sound in this file")
            return Brought(name, sound, sound.size >= seconds * RATE && length > seconds + 0.5)
        } catch (e: CancellationException) {
            // Java counts it among the wrong states below.
            throw e
        } catch (e: IllegalArgumentException) {
            Log.w("Needle", "A sound could not be read", e)
            throw IOException("This kind of file cannot be played here", e)
        } catch (e: IllegalStateException) {
            Log.w("Needle", "A sound could not be read", e)
            // Decoders say so when a file is broken.
            throw IOException("This file cannot be read to its end", e)
        } catch (e: SecurityException) {
            Log.w("Needle", "A sound could not be read", e)
            throw IOException("This file cannot be opened any more", e)
        } catch (e: IOException) {
            Log.w("Needle", "A sound could not be read", e)
            throw if (e.message in KNOWN) e else IOException("This file cannot be opened", e)
        } finally {
            codec?.release()
            source.release()
        }
    }

    private suspend fun decode(source: MediaExtractor, codec: MediaCodec, format: MediaFormat, seconds: Int, length: Double, onFar: (Float) -> Unit): ShortArray {
        var rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        var floats = false
        var to: Resampler? = null
        val info = MediaCodec.BufferInfo()
        var fed = false
        var block = ShortArray(0)
        while (true) {
            coroutineContext.ensureActive()
            if (!fed) codec.dequeueInputBuffer(WAIT).takeIf { it >= 0 }?.let { i ->
                val n = source.readSampleData(codec.getInputBuffer(i)!!, 0)
                fed = n < 0
                codec.queueInputBuffer(i, 0, n.coerceAtLeast(0), if (fed) 0 else source.sampleTime, if (fed) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0)
                if (!fed) source.advance()
            }
            val o = codec.dequeueOutputBuffer(info, WAIT)
            if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                // What comes out can differ from what the file says of itself.
                val now = codec.outputFormat
                rate = now.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                channels = now.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                floats = now.containsKey(MediaFormat.KEY_PCM_ENCODING) && now.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT
            }
            if (o < 0) continue
            val sink = to ?: Resampler(rate, channels, seconds * RATE).also { to = it }
            val bytes = codec.getOutputBuffer(o)!!.order(java.nio.ByteOrder.nativeOrder())
            bytes.position(info.offset).limit(info.offset + info.size)
            val n = info.size / if (floats) 4 else 2
            if (block.size < n) block = ShortArray(n)
            if (floats) { val f = bytes.asFloatBuffer(); for (i in 0 until n) block[i] = (f.get(i) * 32_767).coerceIn(-32_768f, 32_767f).toInt().toShort() } else bytes.asShortBuffer().get(block, 0, n)
            codec.releaseOutputBuffer(o, false)
            sink.add(block, n)
            if (length > 0) onFar((info.presentationTimeUs / 1e6 / length).toFloat().coerceIn(0f, 1f))
            if (sink.full || info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return sink.take()
        }
    }

    private fun nameOf(from: Uri): String {
        val said = try {
            context.contentResolver.query(from, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
        } catch (_: RuntimeException) {
            // It comes from another app, which may answer with anything.
            null
        }
        return said.orEmpty().substringBeforeLast('.').replace('_', ' ').trim().take(80)
    }

    private companion object {
        /** Microseconds to wait for the decoder. */
        const val WAIT = 5_000L
        val KNOWN = setOf("There is no sound in this file")
    }
}
