package com.l0gic0l.phonograph.core

import com.l0gic0l.phonograph.data.history
import com.l0gic0l.phonograph.data.ideas
import java.io.File
import java.io.IOException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PartsTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun wavComesBackAsItWent() {
        val file = File(folder.root, "a.wav")
        val samples = shortArrayOf(0, 1, -1, Short.MAX_VALUE, Short.MIN_VALUE)
        Wav.write(file, samples)
        assertArrayEquals(samples, Wav.read(file))
        assertEquals(44 + 10L, file.length())
        file.writeText("not a sound")
        assertThrows(IOException::class.java) { Wav.read(file) }
    }

    @Test fun hillsAndOutline() {
        val samples = ShortArray(STEP * 3).also { it[STEP] = 16_384 }
        assertArrayEquals(floatArrayOf(0f, 0.5f, 0f), hills(samples), 0f)
        assertEquals(listOf(0, 100, 0), outline(hills(samples), 3))
        assertEquals(48, outline(FloatArray(0)).size)
        assertEquals(48, outline(floatArrayOf(1f)).size)
    }

    @Test fun quietRecordingsAreLiftedAndSilenceIsLeftAlone() {
        assertEquals(0.85f, peak(fillGroove(shortArrayOf(0, 8000)), 0, 2), 0.01f)
        assertEquals(8 * 400, fillGroove(shortArrayOf(400))[0].toInt())
        assertEquals(20, fillGroove(shortArrayOf(20))[0].toInt())
    }

    @Test fun tunesAreInTune() {
        val a = Tune.notes("A4:1 C5:2 G#4:1")
        assertEquals(440.0, a[0].first, 1e-9)
        assertEquals(523.25, a[1].first, 0.01)
        assertEquals(415.30, a[2].first, 0.01)
        for (t in Tune.entries) {
            val s = t.samples()
            assertTrue("${t.title} ${s.size / RATE}", s.size < t.medium.seconds * RATE)
            assertTrue(peak(s, 0, s.size) in 0.7f..0.9f)
        }
    }

    @Test fun clocks() {
        assertEquals("0:00", clock(-1.0))
        assertEquals("1:05", clock(65.9))
    }

    @Test fun theHistoryIsInOrder() {
        assertEquals(history.map { it.year }.sorted(), history.map { it.year })
        assertEquals(history.size, history.map { it.title }.toSet().size)
        assertEquals((1..10).toList(), ideas.map { it.number })
        assertEquals(Medium.entries.toSet(), Medium.inTime.toSet())
        assertEquals(Medium.inTime.map { it.year }, Medium.inTime.map { it.year }.sorted())
        for (m in Medium.entries) assertTrue("$m is in the history", history.any { it.medium == m })
    }

    @Test fun findsTheSoundBetweenTheSilence() {
        val s = ShortArray(6 * RATE) { if (it in 2 * RATE until 4 * RATE) (if (it / 20 % 2 == 0) 9_000 else -9_000) else 60 }
        s[RATE / 2] = 30_000 // The click of a button.
        val (a, b) = soundIn(hills(s))
        assertEquals(1.85, a, 0.03); assertEquals(4.25, b, 0.03)
        val out = cutOut(s, a, b)
        assertEquals(((b - a) * RATE).toInt().toDouble(), out.size.toDouble(), 2.0); assertEquals(0, out.first().toInt()); assertEquals(0, out.last().toInt())
        assertEquals("nothing stands out", 6.0, soundIn(hills(ShortArray(6 * RATE))).second, 0.02)
    }
}
