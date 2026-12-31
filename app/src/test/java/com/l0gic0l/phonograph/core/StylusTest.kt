package com.l0gic0l.phonograph.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StylusTest {
    private fun tone(hz: Double, seconds: Double = 2.0, loud: Double = 0.5) = ShortArray((RATE * seconds).toInt()) { (sin(2 * PI * hz * it / RATE) * loud * 32_767).toInt().toShort() }
    private fun rms(s: ShortArray, from: Int = RATE / 2) = sqrt((from until s.size).sumOf { s[it].toDouble() * s[it] } / (s.size - from))
    private fun crossings(s: ShortArray, from: Int) = (from + 1 until s.size).count { s[it - 1] < 0 && s[it] >= 0 }

    /** The pitch must be right at the right speed, an octave up at twice the speed and an octave down at half. */
    @Test fun pitchFollowsTheSpeed() {
        for (speed in listOf(0.5, 1.0, 2.0)) {
            val stylus = Stylus(tone(800.0, 6.0), Medium.DIAMOND_DISC, surface = 0.0)
            val out = ShortArray(RATE * 2)
            stylus.read(out, speed)
            assertEquals(800 * speed, crossings(out, RATE).toDouble(), 4.0)
        }
    }

    @Test fun aVoiceComesThroughAndRumbleDoesNot() {
        for (m in Medium.entries) {
            val voice = rms(Stylus.render(tone(1000.0), m, 0, 0.0))
            val rumble = rms(Stylus.render(tone(50.0), m, 0, 0.0))
            val shrill = rms(Stylus.render(tone(9000.0), m, 0, 0.0))
            assertTrue("$m rumble", voice > 5 * rumble)
            assertTrue("$m shrill", voice > 5 * shrill)
        }
    }

    /** Each step forward is cleaner than the last, but even foil lets a voice be heard over its noise. */
    @Test fun noiseShrinksWithTheYears() {
        fun noise(m: Medium) = rms(Stylus.render(ShortArray(RATE * 3), m, 0, 1.0))
        val steps = listOf(Medium.TINFOIL, Medium.BROWN_WAX, Medium.GOLD_MOULDED, Medium.BLUE_AMBEROL, Medium.DIAMOND_DISC).map(::noise)
        assertEquals(steps.sortedDescending(), steps)
        for (m in Medium.entries) {
            val voice = rms(Stylus.render(tone(1000.0), m, 0, 0.0))
            println("$m voice ${voice.toInt()} noise ${noise(m).toInt()} worn ${rms(Stylus.render(ShortArray(RATE * 3), m, m.life, 1.0)).toInt()}")
            assertTrue("$m", voice > 4 * noise(m))
        }
    }

    @Test fun wearAddsNoise() {
        for (m in Medium.entries) assertTrue("$m", rms(Stylus.render(ShortArray(RATE * 3), m, m.life, 1.0)) > 1.5 * rms(Stylus.render(ShortArray(RATE * 3), m, 0, 1.0)))
    }

    @Test fun withoutSurfaceThereIsNoNoise() = assertTrue(Stylus.render(ShortArray(RATE), Medium.TINFOIL, 9, 0.0).all { it.toInt() == 0 })

    @Test fun aDrumThatStandsStillIsSilent() {
        val stylus = Stylus(tone(800.0), Medium.TINFOIL, start = 5000.0)
        val out = ShortArray(RATE)
        stylus.read(out, 0.0)
        assertTrue(out.all { abs(it.toInt()) < 2 })
        assertEquals(5000.0, stylus.position, 0.0)
    }

    @Test fun itRunsBackwardsToTheStart() {
        val stylus = Stylus(tone(800.0), Medium.BROWN_WAX, start = RATE.toDouble())
        stylus.read(ShortArray(RATE * 2), -1.0)
        assertEquals(0.0, stylus.position, 0.0)
        assertTrue(stylus.atEnd(-1.0))
    }

    @Test fun theScratchesStayWhereTheyAre() = assertArrayEquals(Stylus.render(tone(700.0), Medium.BROWN_WAX, 3, 1.0), Stylus.render(tone(700.0), Medium.BROWN_WAX, 3, 1.0))

    @Test fun itStopsWhereTheMediumIsFull() {
        val long = ShortArray((Medium.TINFOIL.seconds + 5) * RATE)
        assertEquals(Medium.TINFOIL.seconds * RATE, Stylus.render(long, Medium.TINFOIL, 0, 1.0).size)
        val stylus = Stylus(long, Medium.TINFOIL, start = 1e9)
        assertEquals(Medium.TINFOIL.seconds.toDouble() * RATE, stylus.position, 0.0)
    }

    @Test fun nothingAndNearlyNothingCanBePlayed() {
        for (n in 0..2) Stylus(ShortArray(n), Medium.TINFOIL).read(ShortArray(100), 1.0)
    }

    @Test fun withoutTheMediumItIsTheRecording() {
        val sound = ShortArray(RATE) { (8_000 * kotlin.math.sin(it * 0.12)).toInt().toShort() }
        val needle = Stylus(sound, Medium.TINFOIL).apply { clean = true }
        val out = ShortArray(RATE); needle.read(out, 1.0)
        // Once the drum is up to speed it is the same tone, only a little fainter, and no hiss.
        val quiet = Stylus(ShortArray(RATE), Medium.TINFOIL).apply { clean = true }.let { n -> ShortArray(RATE).also { n.read(it, 1.0) } }
        assertEquals(0f, peak(quiet, RATE / 2, RATE), 0.001f)
        assertEquals(peak(sound, 0, RATE) * 0.88f, peak(out, RATE / 2, RATE), 0.02f)
    }
}
