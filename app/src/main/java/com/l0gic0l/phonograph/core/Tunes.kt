package com.l0gic0l.phonograph.core

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/** The recordings that are on the shelf from the start, played by the app itself. All the tunes are older than any copyright. */
enum class Tune(val title: String, val medium: Medium) {
    /** "Good Morning to All", Mildred J. Hill, 1893: a greeting for the office. */
    MORNING("Good morning to all", Medium.VOICEWRITER),

    /** Edison's first words into the machine were this nursery rhyme. */
    MARY("Mary had a little lamb", Medium.TINFOIL),

    /** "Daisy Bell", Harry Dacre, 1892. */
    DAISY("Daisy Bell", Medium.GOLD_MOULDED),

    /** The hour of the Westminster chimes, for the talking clock Edison had in mind. */
    CHIMES("Three o'clock", Medium.DIAMOND_DISC);

    fun samples(): ShortArray = when (this) {
        MORNING -> "G4:1 G4:1 A4:2 G4:2 C5:2 B4:4 G4:1 G4:1 A4:2 G4:2 D5:2 C5:4 G4:1 G4:1 G5:2 E5:2 C5:2 B4:2 A4:2 F5:1 F5:1 E5:2 C5:2 D5:2 C5:5".let { play(notes("$it $it"), 0.27, PIANO) }
        MARY -> play(notes("E5:1 D5:1 C5:1 D5:1 E5:1 E5:1 E5:2 D5:1 D5:1 D5:2 E5:1 G5:1 G5:2 E5:1 D5:1 C5:1 D5:1 E5:1 E5:1 E5:1 E5:1 D5:1 D5:1 E5:1 D5:1 C5:4"), 0.36, MUSIC_BOX)
        DAISY -> play(
            notes(
                "G5:3 E5:3 C5:3 G4:3 A4:1 B4:1 C5:1 A4:2 C5:1 G4:6 D5:3 G5:3 E5:3 C5:3 A4:1 B4:1 C5:1 D5:2 E5:1 D5:5 " +
                    "E5:1 F5:1 E5:1 D5:1 G5:2 E5:1 D5:1 C5:4 D5:1 E5:2 C5:1 A4:2 C5:1 A4:1 G4:4 " +
                    "G4:1 C5:2 E5:1 D5:2 G4:1 C5:2 E5:1 D5:1 E5:1 F5:1 G5:1 E5:1 C5:1 D5:2 G4:1 C5:5",
            ),
            0.27, REED,
        )
        CHIMES -> play(
            notes(
                "E4:1 G#4:1 F#4:1 B3:3 E4:1 F#4:1 G#4:1 E4:3 G#4:1 E4:1 F#4:1 B3:3 B3:1 F#4:1 G#4:1 E4:5 E3:4 E3:4 E3:6",
            ),
            0.5, BELL,
        )
    }

    companion object {
        private class Voice(val partials: List<Pair<Double, Double>>, val fade: Double, val attack: Double, val held: Boolean)

        private val MUSIC_BOX = Voice(listOf(1.0 to 0.6, 2.0 to 0.12, 3.0 to 0.2, 6.2 to 0.06), 0.7, 0.002, false)
        private val PIANO = Voice(listOf(1.0 to 0.5, 2.0 to 0.24, 3.0 to 0.12, 4.0 to 0.06), 0.9, 0.004, false)
        private val REED = Voice(listOf(1.0 to 0.34, 2.0 to 0.24, 3.0 to 0.16, 4.0 to 0.1, 5.0 to 0.05), 3.0, 0.03, true)
        private val BELL = Voice(listOf(0.5 to 0.16, 1.0 to 0.34, 1.19 to 0.16, 1.5 to 0.1, 2.0 to 0.2, 2.74 to 0.08), 1.7, 0.003, false)

        private val steps = mapOf("C" to 0, "C#" to 1, "D" to 2, "D#" to 3, "E" to 4, "F" to 5, "F#" to 6, "G" to 7, "G#" to 8, "A" to 9, "A#" to 10, "B" to 11)

        /** "G#4:2" is the G sharp above middle C, two beats long. */
        internal fun notes(text: String): List<Pair<Double, Double>> = text.split(" ").map {
            val (name, beats) = it.split(":")
            val key = steps.getValue(name.dropLast(1)) + 12 * (name.last().digitToInt() + 1)
            440 * 2.0.pow((key - 69) / 12.0) to beats.toDouble()
        }

        private fun play(notes: List<Pair<Double, Double>>, beat: Double, voice: Voice): ShortArray {
            val tail = if (voice.held) 0.25 else 1.4
            val out = DoubleArray(((notes.sumOf { it.second } * beat + tail) * RATE).toInt())
            var at = 0.0
            for ((hz, beats) in notes) {
                val from = (at * RATE).toInt()
                val length = beats * beat
                val ring = if (voice.held) length + 0.05 else length + tail
                for (i in 0 until minOf((ring * RATE).toInt(), out.size - from)) {
                    val t = i.toDouble() / RATE
                    val shape = (t / voice.attack).coerceAtMost(1.0) * exp(-t / voice.fade) * ((ring - t) / 0.06).coerceIn(0.0, 1.0)
                    var s = 0.0
                    for ((k, part) in voice.partials) s += part * sin(2 * PI * hz * k * t)
                    out[from + i] += s * shape
                }
                at += length
            }
            val most = out.maxOf { kotlin.math.abs(it) }
            return ShortArray(out.size) { (out[it] / most * 27_000).toInt().toShort() }
        }
    }
}
