package com.l0gic0l.phonograph.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tanh

/** Samples a second of everything the app records and plays. A horn passes far less than this can hold. */
const val RATE = 22_050

/**
 * The point in the groove. It turns a clean recording into the sound of a [medium], from wherever it is and at
 * whatever speed the drum is turned, backwards too.
 *
 * Noise and scratches belong to a place in the groove, not to a moment. So they come round with every turn, run
 * backwards with the voice, and fall silent when the drum stands still.
 *
 * [plays] is how often the groove was played before, [surface] scales the noise and 0 leaves the medium clean.
 */
class Stylus(private val groove: ShortArray, val medium: Medium, plays: Int = 0, private val surface: Double = 1.0, start: Double = 0.0) {
    private val sound = medium.sound

    /** 0 for a new groove, 1 for one that is worn out. */
    private val wear = (plays.toDouble() / medium.life).coerceIn(0.0, 1.5)
    private val lows = Biquad.highPass(sound.low, RATE)
    private val highs = List(2) { Biquad.lowPass(sound.high * (1 - 0.45 * min(wear, 1.0)), RATE) }
    private val horn = Biquad.ring(sound.ring, sound.ringDb, RATE)
    private val turn = RATE / medium.turnsPerSecond
    private val end = min(groove.size.toDouble(), medium.seconds.toDouble() * RATE)
    private val hiss = sound.hiss * (1 + 4 * wear) * surface
    private val scratches = sound.crackle * (1 + 4 * wear) / RATE

    /** Where the point is, in samples. */
    var position = start.coerceIn(0.0, end)
        private set

    /** How fast the drum turns at the moment, 1 being right. It takes a moment to follow the hand or the motor. */
    var speed = 0.0
        private set

    /** Lets the recording itself be heard, without the medium, for as long as it is set. */
    @Volatile var clean = false
    private var bare = 0.0

    /** Whether the point has run off the end it is moving to. */
    fun atEnd(target: Double) = if (target >= 0) position >= end else position <= 0.0

    fun moveTo(sample: Double) { position = sample.coerceIn(0.0, end) }

    /** Fills [out] with the next moment of sound, while the drum is driven at [target] times its right speed. */
    fun read(out: ShortArray, target: Double) {
        for (i in out.indices) {
            speed += (target - speed) * GRIP
            if (abs(speed) < 1e-4) speed = 0.0
            val angle = 2 * PI * position / turn
            // An axle a little off its middle gives the wow; the teeth of the gears give the flutter.
            val steady = 1 + surface.coerceAtMost(1.0) * (sound.wow * sin(angle) + sound.flutter * sin(angle * 17))
            position = (position + speed * steady).coerceIn(0.0, end)
            // A magnet or a horn hears movement, so the slower the drum, the fainter the sound.
            val motion = min(1.0, abs(speed) * 1.6)
            var s = tanh(at(position) * sound.drive) / tanh(sound.drive)
            s += (noise(floor(position).toLong()) * hiss + scratch(position)) * 1.6
            s = lows.step(s * motion)
            for (f in highs) s = f.step(s)
            s = horn.step(s) * sound.loudness * (1 - 0.35 * min(wear, 1.0))
            // From one to the other within a hundredth of a second, so that it doesn't click.
            bare = (bare + if (clean) FADE else -FADE).coerceIn(0.0, 1.0)
            out[i] = ((tanh(s * 0.9) * (1 - bare) + at(position) * motion * 0.9 * bare) * 32_000).toInt().toShort()
        }
    }

    /** The groove between two samples, on the straight line from one to the other. */
    private fun at(p: Double): Double {
        val i = p.toInt()
        if (i >= groove.size) return 0.0
        val a = groove[i] / 32_768.0
        val b = (if (i + 1 < groove.size) groove[i + 1] else 0) / 32_768.0
        return a + (b - a) * (p - i)
    }

    private fun scratch(p: Double): Double {
        if (surface == 0.0) return 0.0
        val i = floor(p).toLong()
        var s = 0.0
        val h = hash(i)
        if ((h ushr 32 and 0xFFFFF) / 1_048_576.0 < scratches) s += (0.35 + 0.65 * (h and 0xFF) / 255.0) * (if (h and 0x100 == 0L) 1 else -1)
        // One long scratch runs along the drum, so it ticks once a turn, a little less at some turns than at others.
        val inTurn = p % turn
        if (inTurn < 3) s += (0.25 + 0.5 * wear) * noise((p / turn).toLong() * 31 + 7)
        return s * surface * (0.35 + hiss * 8).coerceAtMost(1.0)
    }

    companion object {
        /** How much of the way to a new speed the drum goes in one sample; about a tenth of a second for most of it. */
        private const val GRIP = 1.0 / (0.06 * RATE)

        private const val FADE = 100.0 / RATE

        /** Seconds of a recording that are heard on each medium of the [journey]. */
        private const val STAY = 8

        internal fun hash(i: Long): Long {
            var z = i * -0x61c8864680b583ebL + 0x1234567
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
            z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
            return z xor (z ushr 31)
        }

        /** The same number between -1 and 1 for the same place, every time. */
        internal fun noise(i: Long): Double = (hash(i) ushr 11) * (2.0 / (1L shl 53)) - 1

        /** The whole of [groove] as it sounds on [medium], for sharing. */
        fun render(groove: ShortArray, medium: Medium, plays: Int, surface: Double): ShortArray {
            val stylus = Stylus(groove, medium, plays, surface)
            stylus.speed = 1.0
            val out = ShortArray(min(groove.size, medium.seconds * RATE))
            stylus.read(out, 1.0)
            return out
        }

        /** The first words of [groove] on every medium there was, one after the other, from the foil to the last disc. */
        fun journey(groove: ShortArray, surface: Double): ShortArray {
            val start = (soundIn(hills(groove)).first * RATE).toInt().coerceIn(0, groove.size)
            val part = groove.copyOfRange(start, min(groove.size, start + STAY * RATE))
            val pause = ShortArray(RATE / 2)
            return Medium.inTime.flatMap { listOf(render(part, it, 0, surface), pause) }.dropLast(1).let { all ->
                val out = ShortArray(all.sumOf { it.size })
                var at = 0
                for (a in all) { a.copyInto(out, at); at += a.size }
                out
            }
        }
    }
}
