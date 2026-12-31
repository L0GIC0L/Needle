package com.l0gic0l.phonograph.core

import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** WAV files of the one kind this app writes: 16-bit mono at [RATE]. */
object Wav {
    private const val HEAD = 44

    fun write(file: File, samples: ShortArray) {
        val bytes = ByteBuffer.allocate(HEAD + samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        bytes.put("RIFF".toByteArray()).putInt(36 + samples.size * 2).put("WAVEfmt ".toByteArray())
        bytes.putInt(16).putShort(1).putShort(1).putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
        bytes.put("data".toByteArray()).putInt(samples.size * 2)
        bytes.asShortBuffer().put(samples)
        file.writeBytes(bytes.array())
    }

    fun read(file: File): ShortArray = read(file.readBytes(), file.name)

    fun read(from: ByteArray, name: String = "This"): ShortArray {
        val bytes = ByteBuffer.wrap(from).order(ByteOrder.LITTLE_ENDIAN)
        if (bytes.capacity() < HEAD || bytes.getInt(0) != 0x46464952 || bytes.getInt(24) != RATE) throw IOException("$name is not a recording of this app")
        bytes.position(HEAD)
        return ShortArray(bytes.remaining() / 2).also { bytes.asShortBuffer().get(it) }
    }
}
