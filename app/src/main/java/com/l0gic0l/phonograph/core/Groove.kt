package com.l0gic0l.phonograph.core

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/** Samples in one step of the drawn groove, about 12 milliseconds. */
const val STEP = 256

/** The loudest sample of every [STEP], 0 to 1: the hills and dales as they are drawn. */
fun hills(samples: ShortArray, count: Int = samples.size): FloatArray =
    FloatArray((count + STEP - 1) / STEP) { i -> peak(samples, i * STEP, minOf((i + 1) * STEP, count)) }

fun peak(samples: ShortArray, from: Int, to: Int): Float {
    var most = 0
    for (i in from until to) most = max(most, abs(samples[i].toInt()))
    return most / 32_768f
}

/** [hills] squeezed into [bars] numbers from 0 to 100, for the little picture on the shelf. */
fun outline(hills: FloatArray, bars: Int = 48): List<Int> {
    if (hills.isEmpty()) return List(bars) { 0 }
    val loudest = hills.max().coerceAtLeast(0.02f)
    return List(bars) { b ->
        val from = b * hills.size / bars
        val to = max(from + 1, (b + 1) * hills.size / bars)
        var most = 0f
        for (i in from until minOf(to, hills.size)) most = max(most, hills[i])
        (most / loudest * 100).roundToInt()
    }
}

/** Makes a quiet recording louder, up to eight times, so that it fills the groove. */
fun fillGroove(samples: ShortArray): ShortArray {
    val most = peak(samples, 0, samples.size)
    if (most < 0.004f) return samples
    val gain = (0.85f / most).coerceIn(1f, 8f)
    if (gain == 1f) return samples
    return ShortArray(samples.size) { (samples[it] * gain).toInt().toShort() }
}

/** Where the sound in [hills] begins and ends, in seconds, with a breath to either side. All of it when nothing stands out. */
fun soundIn(hills: FloatArray): Pair<Double, Double> {
    val step = STEP.toDouble() / RATE
    val whole = 0.0 to hills.size * step
    // A click is no sound: a good part of the steps around it must be loud too.
    val least = maxOf(0.015f, (hills.maxOrNull() ?: 0f) * 0.07f)
    fun sounds(i: Int) = hills[i] >= least && (i - 3..i + 3).count { hills.getOrElse(it) { 0f } >= least } >= 4
    val first = hills.indices.firstOrNull(::sounds) ?: return whole
    val last = hills.indices.last(::sounds)
    return maxOf(0.0, first * step - 0.15) to minOf(whole.second, (last + 1) * step + 0.25)
}

/** The part of [samples] between two places in seconds. Its ends swell and fade for a moment, so that they don't click. */
fun cutOut(samples: ShortArray, from: Double, to: Double): ShortArray {
    val a = (from * RATE).toInt().coerceIn(0, samples.size)
    val out = samples.copyOfRange(a, (to * RATE).toInt().coerceIn(a, samples.size))
    val soft = minOf(RATE / 200, out.size / 2)
    for (i in 0 until soft) {
        if (a > 0) out[i] = (out[i] * i / soft).toShort()
        if (a + out.size < samples.size) out[out.size - 1 - i] = (out[out.size - 1 - i] * i / soft).toShort()
    }
    return out
}

/** "1:05" */
fun clock(seconds: Double): String {
    val s = seconds.toInt().coerceAtLeast(0)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}
