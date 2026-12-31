package com.l0gic0l.phonograph.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResamplerTest {
    private fun tone(hz: Double, rate: Int, channels: Int, seconds: Int = 2) = ShortArray(rate * seconds * channels) { (sin(2 * PI * hz * (it / channels) / rate) * 16_000).toInt().toShort() }
    private fun crossings(s: ShortArray) = (1 until s.size).count { s[it - 1] < 0 && s[it] >= 0 }
    private fun brought(sound: ShortArray, rate: Int, channels: Int, piece: Int = 4_608, most: Int = 60 * RATE): ShortArray =
        Resampler(rate, channels, most).also { r -> sound.toList().chunked(piece).forEach { r.add(it.toShortArray()) } }.take()

    /** Length and pitch stay the same from any rate, in any pieces. */
    @Test fun keepsLengthAndPitch() {
        for (rate in listOf(8_000, 16_000, RATE, 44_100, 48_000)) for (channels in 1..2) {
            val out = brought(tone(500.0, rate, channels), rate, channels, piece = 1_000 * channels)
            assertEquals("$rate length", 2.0, out.size / RATE.toDouble(), 0.001)
            assertEquals("$rate pitch", 1000.0, crossings(out).toDouble(), 2.0)
            assertTrue("$rate loudness", out.maxOf { abs(it.toInt()) } in 14_500..17_500)
        }
    }

    /** 20 kHz would come back as 2,050 Hz. */
    @Test fun tonesThatDoNotFitAreGone() = assertTrue(brought(tone(20_000.0, 48_000, 1), 48_000, 1).drop(500).maxOf { abs(it.toInt()) } < 900)

    @Test fun stopsWhenItIsFull() {
        val r = Resampler(44_100, 2, RATE)
        r.add(tone(500.0, 44_100, 2))
        assertTrue(r.full); assertEquals(RATE, r.take().size)
    }
}
