package com.l0gic0l.phonograph.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import com.l0gic0l.phonograph.core.RATE
import java.io.IOException
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Hears the voice. The permission has to be there already. */
interface Ear {
    /** Hands over what it hears, block by block at [RATE], until [onBlock] returns false or the coroutine is cancelled. */
    suspend fun listen(onBlock: (ShortArray) -> Boolean)
}

/** Lets the sound out. */
interface Mouth {
    /**
     * Plays blocks filled by [fill] until it returns false or the coroutine is cancelled. [onSilenced] is called when
     * another app takes the loudspeaker.
     */
    suspend fun speak(onSilenced: () -> Unit, fill: (ShortArray) -> Boolean)
}

class Microphone : Ear {
    @SuppressLint("MissingPermission")
    override suspend fun listen(onBlock: (ShortArray) -> Boolean) = withContext(Dispatchers.IO) {
        // 44,100 is the one rate every phone has.
        val rate = 2 * RATE
        val least = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (least <= 0) throw IOException("no microphone")
        val mic = AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(least * 2, 8 * BLOCK))
        try {
            if (mic.state != AudioRecord.STATE_INITIALIZED) throw IOException("the microphone is busy")
            mic.startRecording()
            val raw = ShortArray(2 * BLOCK)
            val half = Halver()
            while (true) {
                coroutineContext.ensureActive()
                val n = mic.read(raw, 0, raw.size)
                if (n < 0) throw IOException("the microphone stopped")
                if (n > 1 && !onBlock(half.halve(raw, n))) break
            }
        } finally {
            if (mic.recordingState == AudioRecord.RECORDSTATE_RECORDING) mic.stop()
            mic.release()
        }
    }
}

/** Takes every other sample, after smoothing away the tones that the lower rate cannot hold. */
internal class Halver {
    private val taps = doubleArrayOf(-0.0315, 0.0, 0.2815, 0.5, 0.2815, 0.0, -0.0315)
    private val past = DoubleArray(taps.size)
    private var odd = false

    fun halve(raw: ShortArray, n: Int): ShortArray {
        val out = ShortArray(n / 2 + 1)
        var count = 0
        for (i in 0 until n) {
            for (k in past.size - 1 downTo 1) past[k] = past[k - 1]
            past[0] = raw[i].toDouble()
            if (odd) {
                var s = 0.0
                for (k in taps.indices) s += taps[k] * past[k]
                out[count++] = s.coerceIn(-32_768.0, 32_767.0).toInt().toShort()
            }
            odd = !odd
        }
        return out.copyOf(count)
    }
}

class Loudspeaker(context: Context) : Mouth {
    private val manager = context.getSystemService(AudioManager::class.java)

    override suspend fun speak(onSilenced: () -> Unit, fill: (ShortArray) -> Boolean) = withContext(Dispatchers.IO) {
        val kind = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
        val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(kind)
            .setOnAudioFocusChangeListener { if (it == AudioManager.AUDIOFOCUS_LOSS || it == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) onSilenced() }.build()
        val format = AudioFormat.Builder().setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()
        val least = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val track = AudioTrack.Builder().setAudioAttributes(kind).setAudioFormat(format).setBufferSizeInBytes(maxOf(least, 4 * BLOCK)).build()
        manager.requestAudioFocus(focus)
        try {
            track.play()
            val block = ShortArray(BLOCK)
            var more = true
            while (more) {
                coroutineContext.ensureActive()
                more = fill(block)
                if (track.write(block, 0, block.size) < 0) throw IOException("the loudspeaker stopped")
            }
            // Lets what is still in the buffer be heard.
            track.stop()
            kotlinx.coroutines.delay(1000L * maxOf(least / 2, BLOCK * 2) / RATE)
        } finally {
            track.release()
            manager.abandonAudioFocusRequest(focus)
        }
    }
}

/** Samples at a time: about a thirtieth of a second. */
internal const val BLOCK = 768
