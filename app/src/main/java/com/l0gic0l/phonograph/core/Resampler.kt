package com.l0gic0l.phonograph.core

/**
 * Takes sound at any [rate] and any number of [channels] down to one channel at [RATE], piece by piece, and stops
 * when [most] samples are there.
 */
class Resampler(private val rate: Int, private val channels: Int, private val most: Int) {
    // Tones that RATE cannot hold would come back as wrong ones.
    private val smooth = if (rate > RATE) List(3) { Biquad.lowPass(RATE * 0.42, rate) } else emptyList()
    private val step = rate.toDouble() / RATE
    private var out = ShortArray(minOf(most, 10 * RATE))
    private var size = 0
    /** Where the next sample lies between the [last] one that came and the one after it. */
    private var next = 0.0
    private var last = 0.0
    private var begun = false

    /** Whether it wants no more. */
    val full get() = size >= most

    /** Takes [count] numbers of [block], in which the channels take turns. */
    fun add(block: ShortArray, count: Int = block.size) {
        var i = 0
        while (i + channels <= count && !full) {
            var s = 0.0
            for (c in 0 until channels) s += block[i + c]
            s /= channels
            for (f in smooth) s = f.step(s)
            if (!begun) { begun = true; last = s; i += channels; continue }
            while (next < 1 && !full) {
                put(last + (s - last) * next)
                next += step
            }
            next -= 1
            last = s
            i += channels
        }
    }

    private fun put(s: Double) {
        if (size == out.size) out = out.copyOf(minOf(size.toLong() * 2, most.toLong()).toInt())
        out[size++] = s.coerceIn(-32_768.0, 32_767.0).toInt().toShort()
    }

    fun take(): ShortArray = out.copyOf(size)
}
