package com.l0gic0l.phonograph.ui

import com.l0gic0l.phonograph.audio.Ear
import com.l0gic0l.phonograph.audio.Mouth
import com.l0gic0l.phonograph.core.RATE
import java.io.IOException
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.yield

/** Hears a steady tone for as long as anybody listens. It waits before the block at which it is [paused]. */
class TestEar(var broken: Boolean = false, var paused: Int = Int.MAX_VALUE) : Ear {
    override suspend fun listen(onBlock: (ShortArray) -> Boolean) {
        if (broken) throw IOException()
        var n = 0
        while (true) {
            if (n >= paused) kotlinx.coroutines.awaitCancellation()
            val from = n * 1024
            if (!onBlock(ShortArray(1024) { (sin(2 * PI * 500 * (from + it) / RATE) * 9000 * (1 + sin((from + it) / 3000.0)) / 2).toInt().toShort() })) return
            n++
            yield()
        }
    }
}

/** Plays into nothing, and keeps count. */
class TestMouth(var paused: Int = Int.MAX_VALUE) : Mouth {
    var blocks = 0
    override suspend fun speak(onSilenced: () -> Unit, fill: (ShortArray) -> Boolean) {
        val block = ShortArray(1024)
        var n = 0
        while (fill(block)) {
            blocks++
            if (++n >= paused) kotlinx.coroutines.awaitCancellation()
            yield()
        }
    }
}
