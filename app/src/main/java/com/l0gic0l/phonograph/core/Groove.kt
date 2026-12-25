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

/** "1:05" */
fun clock(seconds: Double): String {
    val s = seconds.toInt().coerceAtLeast(0)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}
