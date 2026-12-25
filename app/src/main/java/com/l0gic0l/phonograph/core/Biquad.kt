package com.l0gic0l.phonograph.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** A filter of the second order, after Robert Bristow-Johnson's Audio EQ Cookbook. */
internal class Biquad private constructor(private val b0: Double, private val b1: Double, private val b2: Double, private val a1: Double, private val a2: Double) {
    private var x1 = 0.0
    private var x2 = 0.0
    private var y1 = 0.0
    private var y2 = 0.0

    fun step(x: Double): Double {
        val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2 = x1; x1 = x
        y2 = y1; y1 = y
        return y
    }

    companion object {
        private const val Q = 0.7071

        fun lowPass(hz: Double, rate: Int): Biquad {
            val w = 2 * PI * hz / rate
            val alpha = sin(w) / (2 * Q)
            val a0 = 1 + alpha
            return Biquad((1 - cos(w)) / 2 / a0, (1 - cos(w)) / a0, (1 - cos(w)) / 2 / a0, -2 * cos(w) / a0, (1 - alpha) / a0)
        }

        fun highPass(hz: Double, rate: Int): Biquad {
            val w = 2 * PI * hz / rate
            val alpha = sin(w) / (2 * Q)
            val a0 = 1 + alpha
            return Biquad((1 + cos(w)) / 2 / a0, -(1 + cos(w)) / a0, (1 + cos(w)) / 2 / a0, -2 * cos(w) / a0, (1 - alpha) / a0)
        }

        /** Lifts the tones around [hz] by [db], as a horn rings. */
        fun ring(hz: Double, db: Double, rate: Int): Biquad {
            val a = 10.0.pow(db / 40)
            val w = 2 * PI * hz / rate
            val alpha = sin(w) / (2 * 1.4)
            val a0 = 1 + alpha / a
            return Biquad((1 + alpha * a) / a0, -2 * cos(w) / a0, (1 - alpha * a) / a0, -2 * cos(w) / a0, (1 - alpha / a) / a0)
        }
    }
}
