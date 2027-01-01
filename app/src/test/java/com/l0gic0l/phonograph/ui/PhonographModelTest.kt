package com.l0gic0l.phonograph.ui

import android.net.Uri
import com.l0gic0l.phonograph.audio.Brought
import com.l0gic0l.phonograph.audio.Filmer
import com.l0gic0l.phonograph.audio.Loader
import com.l0gic0l.phonograph.audio.PhoneFilm
import com.l0gic0l.phonograph.core.Medium
import com.l0gic0l.phonograph.core.RATE
import com.l0gic0l.phonograph.core.Wav
import com.l0gic0l.phonograph.data.Tab
import com.l0gic0l.phonograph.data.UiPrefs
import com.l0gic0l.phonograph.data.ideas
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.junit.rules.TemporaryFolder

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PhonographModelTest {
    @get:Rule val folder = TemporaryFolder()
    private val main = StandardTestDispatcher()
    private val ear = TestEar()
    private val mouth = TestMouth()

    private var loader = Loader { _, _, _ -> throw IOException("This file cannot be opened") }

    @Before fun begin() = Dispatchers.setMain(main)
    @After fun end() = Dispatchers.resetMain()

    private var filmer = Filmer { _, _, _, _ -> throw IOException("This phone could not make the video") }
    private fun model() = PhonographModel(folder.root, File(folder.root, "shared"), ear, mouth, main, { 1_700_000_000_000 }, { uri, seconds, far -> loader.load(uri, seconds, far) }, { to, sound, picture, far -> filmer.film(to, sound, picture, far) })
    private fun test(body: suspend TestScope.(PhonographModel) -> Unit) = runTest(main) { val m = model(); advanceUntilIdle(); m.take(m.recordings.first { it.name.startsWith("Mary") }, false); advanceUntilIdle(); body(m) }

    @Test fun startsWithTheTunesOnTheVoicewriter() = runTest(main) {
        val m = model(); advanceUntilIdle()
        assertEquals(4, m.recordings.size)
        assertEquals("Good morning to all", m.current?.name)
        assertEquals(Medium.VOICEWRITER, m.medium)
        assertTrue(m.groove.isNotEmpty())
    }

    @Test fun recordsUntilTheFoilIsFull() = test { m ->
        m.record(); advanceUntilIdle()
        assertEquals(Doing.NOTHING, m.doing)
        assertEquals(5, m.recordings.size)
        assertEquals("Recording 1", m.current?.name)
        assertEquals(40.0, m.current!!.seconds, 1e-6)
        assertEquals("Tinfoil is full after 40 seconds", m.messages.first().text)
    }

    @Test fun aRecordingIsThereAfterARestart() = test { m ->
        m.tryIdea(ideas[6]); m.record(); advanceUntilIdle()
        val again = model(); advanceUntilIdle()
        assertEquals("Talking clock", again.recordings.first().name)
        assertEquals(m.recordings, again.recordings)
        assertNull(m.idea)
    }

    @Test fun aBrokenMicrophoneLeavesThingsAsTheyWere() = test { m ->
        ear.broken = true
        m.record(); advanceUntilIdle()
        assertEquals(4, m.recordings.size)
        assertEquals("Mary had a little lamb", m.current?.name)
        assertTrue(m.groove.isNotEmpty())
        assertEquals("The microphone cannot be used right now", m.messages.first().text)
    }

    @Test fun playsToTheEndAndWears() = test { m ->
        m.togglePlay(); advanceUntilIdle()
        assertEquals(Doing.NOTHING, m.doing)
        assertEquals(m.length, m.place, 0.01)
        assertEquals(1, m.current!!.playsOn(Medium.TINFOIL))
        m.cutAfresh()
        assertEquals(0, m.current!!.playsOn(Medium.TINFOIL))
        m.togglePlay(); advanceUntilIdle()
        assertEquals("starts again from the front", 1, m.current!!.playsOn(Medium.TINFOIL))
    }

    @Test fun backwardsFromTheStartBeginsAtTheEnd() = test { m ->
        m.turnRound(); m.togglePlay(); advanceUntilIdle()
        assertEquals(0.0, m.place, 0.01)
        assertEquals(1, m.current!!.playsOn(Medium.TINFOIL))
    }

    @Test fun theMediumCanChangeUnderTheNeedle() = test { m ->
        mouth.paused = 20
        m.togglePlay(); advanceUntilIdle()
        val at = m.place
        m.pick(Medium.DIAMOND_DISC)
        assertEquals(at, m.place, 1e-9)
        assertEquals("diamonddisc", m.current?.medium)
        assertEquals(Doing.PLAYING, m.doing)
    }

    @Test fun anotherRecordingTakesOver() = test { m ->
        mouth.paused = 20
        m.togglePlay(); advanceUntilIdle()
        mouth.paused = Int.MAX_VALUE
        m.take(m.recordings.first { it.name == "Daisy Bell" }, true); advanceUntilIdle()
        assertEquals("Daisy Bell", m.current?.name)
        assertEquals(Doing.NOTHING, m.doing)
        assertEquals(m.length, m.place, 0.01)
    }

    @Test fun deletingCanBeUndoneUntilItSettles() = test { m ->
        m.take(m.recordings[0], false); advanceUntilIdle()
        val first = m.recordings[0]
        m.delete(first)
        assertNull(m.current)
        m.messages.first().undo!!(); advanceUntilIdle()
        assertEquals(first, m.recordings[0])
        assertEquals(first, m.current)
        m.settleDeletes(); advanceUntilIdle()
        assertEquals(4, model().also { advanceUntilIdle() }.recordings.size)
        m.delete(first); m.settleDeletes(); advanceUntilIdle()
        assertFalse(File(folder.root, "shelf/${first.id}.wav").exists())
        assertEquals(3, model().also { advanceUntilIdle() }.recordings.size)
    }

    @Test fun whatWasTrimmedCanBeBroughtBack() = test { m ->
        val old = m.current!!
        m.mark(Tab.LENGTH); m.seek(0.5f); m.mark(Tab.CORRECTION)
        val half = m.place
        m.trim(m.current!!, half - 1, half + 2); advanceUntilIdle()
        val new = m.current!!
        assertEquals(old.name, new.name); assertEquals(3.0, new.seconds, 0.001);
        assertEquals("the marks move along", listOf(Tab.CORRECTION), new.marks.map { it.tab }); assertEquals(1.0, new.marks[0].at, 0.001)
        assertEquals("short, and the same after a restart", new, model().also { advanceUntilIdle() }.recordings.first { it.name == old.name })
        assertEquals(4, m.recordings.size)
    }

    @Test fun waxIsShavedAndRecordedOnAgain() = test { m ->
        m.pick(Medium.BROWN_WAX); advanceUntilIdle()
        val old = m.current!!
        m.shave(); advanceUntilIdle()
        val new = m.current!!
        assertEquals(old.name, new.name); assertEquals(1, new.shaved); assertEquals(180.0, new.seconds, 1e-6); assertEquals(4, m.recordings.size)
        m.messages.first().undo!!(); advanceUntilIdle()
        assertEquals(old.id, m.current?.id); assertEquals(0, m.current!!.shaved); assertEquals(old.seconds, m.current!!.seconds, 1e-9)
        m.settleDeletes(); advanceUntilIdle()
        assertEquals("no sound is left over", 4, File(folder.root, "shelf").listFiles()!!.count { it.extension in setOf("wav", "aside") })
        // Thinner every time, until there is no more to take off.
        repeat(12) { m.shave(); advanceUntilIdle(); m.settleDeletes(); advanceUntilIdle() }
        assertEquals(10, m.current!!.shaved)
        assertEquals(m.recordings, model().also { advanceUntilIdle() }.recordings)
    }

    @Test fun whatIsNotSoftOrNotRecordedIsNotShaved() = test { m ->
        m.pick(Medium.GOLD_MOULDED); val id = m.current!!.id
        m.shave(); advanceUntilIdle(); assertEquals(id, m.current!!.id)
        m.pick(Medium.EDIPHONE); ear.broken = true
        m.shave(); advanceUntilIdle()
        assertEquals("nothing is lost without a new sound", id, m.current!!.id); assertEquals(0, m.shaved)
    }

    @Test fun trimmingIsUndoneWithTheNewName() = test { m ->
        val old = m.current!!
        m.trim(old, 1.0, 3.0); advanceUntilIdle()
        m.rename(m.current!!, "Lamb")
        m.messages.first().undo!!(); advanceUntilIdle()
        assertEquals(old.id, m.current?.id); assertEquals(old.seconds, m.current!!.seconds, 1e-9); assertEquals("Lamb", m.current?.name)
        m.settleDeletes(); advanceUntilIdle()
        assertEquals(m.recordings, model().also { advanceUntilIdle() }.recordings)
        assertEquals("no sound is left over", 4, File(folder.root, "shelf").listFiles()!!.count { it.extension in setOf("wav", "aside") })
    }

    @Test fun oneMessageSettlesOnlyItsOwn() = test { m ->
        val (a, b) = m.recordings
        m.delete(a); m.delete(b)
        val first = m.messages.first(); val second = m.messages.first()
        m.settleDeletes(first); advanceUntilIdle()
        assertFalse(File(folder.root, "shelf/${a.id}.wav").exists())
        second.undo!!(); advanceUntilIdle()
        assertTrue(File(folder.root, "shelf/${b.id}.wav").exists()); assertTrue(b in m.recordings)
    }

    @Test fun listensToAPart() = test { m ->
        m.listen(m.recordings[1], 1.0, 2.0); advanceUntilIdle()
        assertEquals(m.recordings[1], m.current); assertEquals(2.0, m.place, 0.1); assertEquals(Doing.NOTHING, m.doing)
    }

    @Test fun aListThatCannotBeReadLosesNoSound() = test { m ->
        File(folder.root, "shelf/shelf.json").writeText("{ broken")
        val again = model(); advanceUntilIdle()
        assertEquals(m.recordings.map { it.id }.toSet(), again.recordings.map { it.id }.toSet())
    }

    @Test fun theCleanRecordingIsHeardOnlyWhileItPlays() = test { m ->
        m.compare(true); assertFalse(m.clean)
        mouth.paused = 5; m.togglePlay(); testScheduler.runCurrent()
        m.compare(true); assertTrue(m.clean); m.pick(Medium.BROWN_WAX); assertTrue("also on another medium", m.clean)
        m.compare(false); assertFalse(m.clean)
        m.compare(true); m.take(m.recordings[1], false); advanceUntilIdle(); assertFalse(m.clean)
    }

    @Test fun sharesTheJourneyThroughAllMedia() = test { m ->
        var out: File? = null
        m.exportJourney(m.current!!) { out = it }; advanceUntilIdle()
        assertEquals("Mary had a little lamb (1877 to 1953).wav", out!!.name)
        assertEquals("eight of them, with a breath in between", 8 * minOf(8.0, m.current!!.seconds) + 3.5, Wav.read(out!!).size / RATE.toDouble(), 0.3)
    }

    @Test fun makesAVideo() = test { m ->
        filmer = Filmer { to, sound, picture, far -> picture(3); far(0.5f); assertEquals(0.5f, m.filming); Wav.write(to, sound) }
        var out: File? = null
        val asked = ArrayList<Int>()
        m.exportFilm(m.current!!, { n, sound, hills -> asked += n; assertTrue(hills.size >= sound.size / 256); IntArray(0) }) { out = it }; advanceUntilIdle()
        assertEquals("Mary had a little lamb (Tinfoil).mp4", out!!.name); assertEquals(listOf(3), asked); assertNull(m.filming)
        filmer = Filmer { _, _, _, _ -> awaitCancellation() }
        m.exportFilm(m.current!!, { _, _, _ -> IntArray(0) }) { throw AssertionError("it was stopped") }; advanceUntilIdle()
        m.stopFilming(); advanceUntilIdle(); assertNull(m.filming)
        filmer = Filmer { _, _, _, _ -> throw IOException("This phone could not make the video") }
        m.exportFilm(m.current!!, { _, _, _ -> IntArray(0) }) { throw AssertionError("there is none") }; advanceUntilIdle()
        assertEquals("This phone could not make the video", m.messages.first().text)
    }

    @Test fun theShelfGoesIntoOneFileAndComesBack() = test { m ->
        m.record(); advanceUntilIdle(); m.rename(m.current!!, "My \u201Cvoice\u201D"); advanceUntilIdle()
        val mine = m.current!!
        val file = java.io.ByteArrayOutputStream()
        m.backUp { file }; advanceUntilIdle(); assertNull(m.packing)
        m.restore { file.toByteArray().inputStream() }; advanceUntilIdle()
        assertEquals("nothing twice", 5, m.recordings.size)
        // Another phone, with its own tunes.
        val other = PhonographModel(File(folder.root, "other"), File(folder.root, "shared"), ear, mouth, main); advanceUntilIdle()
        other.restore { file.toByteArray().inputStream() }; advanceUntilIdle()
        assertEquals(5, other.recordings.size); assertEquals(mine, other.recordings.first())
        assertTrue(m.hillsOf(mine)!!.contentEquals(other.hillsOf(mine)!!))
        val again = PhonographModel(File(folder.root, "other"), File(folder.root, "shared"), ear, mouth, main); advanceUntilIdle()
        assertEquals(other.recordings, again.recordings)
    }

    @Test fun whatIsNoBackupIsTurnedAway() = test { m ->
        m.restore { "hello".byteInputStream() }; advanceUntilIdle()
        assertEquals("This is not a backup of Needle", m.messages.first().text)
        // One that wants to write somewhere else, and one that has no sound in it.
        val bad = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(bad).use { z ->
            fun put(name: String, bytes: ByteArray) { z.putNextEntry(java.util.zip.ZipEntry(name)); z.write(bytes) }
            put("shelf.json", """[{"id":"../../evil","name":"x","madeAt":5,"medium":"none","seconds":9,"outline":[]},{"id":"b","name":"y","madeAt":6,"medium":"none","seconds":9,"outline":[]}]""".toByteArray())
            val wav = folder.newFile().also { Wav.write(it, ShortArray(RATE) { 900 }) }
            put("../../evil.wav", wav.readBytes()); put("b.wav", "no sound".toByteArray())
        }
        m.restore { bad.toByteArray().inputStream() }; advanceUntilIdle()
        assertEquals(5, m.recordings.size)
        val r = m.recordings.first { it.name == "x" }
        assertEquals(36, r.id.length); assertEquals(1.0, r.seconds, 1e-9)
        assertTrue(folder.root.parentFile!!.walk().none { it.name == "evil.wav" })
        m.restore { throw java.io.FileNotFoundException() }; advanceUntilIdle(); assertNull(m.unpacking)
    }

    @Test fun colorsAsTelevisionHasThem() {
        fun all(c: Int) = listOf(PhoneFilm.luma(c), PhoneFilm.blue(c, c), PhoneFilm.red(c, c)).map { it.toInt() and 255 }
        assertEquals(listOf(16, 128, 128), all(0xFF000000.toInt()))
        assertEquals(listOf(235, 128, 128), all(0xFFFFFFFF.toInt()))
        assertEquals(listOf(63, 102, 240), all(0xFFFF0000.toInt()))
        assertEquals(listOf(32, 240, 118), all(0xFF0000FF.toInt()))
    }

    @Test fun sharesWhatIsHeard() = test { m ->
        var out: File? = null
        m.export(m.current!!) { out = it }; advanceUntilIdle()
        assertEquals("Mary had a little lamb (Tinfoil).wav", out!!.name)
        assertEquals(m.current!!.seconds, Wav.read(out!!).size.toDouble() / RATE, 1e-3)
    }

    @Test fun settingsAreKept() = test { m ->
        m.update(UiPrefs(wear = false, customHue = 12f)); advanceUntilIdle()
        assertEquals(UiPrefs(wear = false, customHue = 12f), model().prefs)
    }

    @Test fun theTabsMarkTheSlip() = test { m ->
        m.pick(Medium.VOICEWRITER)
        ear.paused = 40
        m.record(); advanceUntilIdle()
        val at = m.place
        m.mark(Tab.LENGTH); m.mark(Tab.LENGTH); m.mark(Tab.CORRECTION)
        assertEquals("one press counts once", listOf(Tab.LENGTH, Tab.CORRECTION), m.slip.map { it.tab })
        assertEquals(at, m.slip[0].at, 1e-9)
        m.take(m.recordings[1], false)
        assertEquals("nothing else goes on while it records", Doing.RECORDING, m.doing)
    }

    @Test fun marksAreKeptAndCanBeCleared() = test { m ->
        m.seek(0.5f); m.mark(Tab.CORRECTION)
        m.seek(0.25f); m.mark(Tab.LENGTH); advanceUntilIdle()
        assertEquals("in the order of the recording", listOf(Tab.LENGTH, Tab.CORRECTION), m.slip.map { it.tab })
        val again = model(); advanceUntilIdle()
        assertEquals(m.slip, again.recordings.first { it.id == m.current!!.id }.marks)
        m.clearSlip()
        assertTrue(m.slip.isEmpty())
    }

    @Test fun anOlderShelfGetsTheNewTuneOnce() = test { m ->
        m.delete(m.recordings[0]); m.settleDeletes(); advanceUntilIdle()
        assertEquals("deleted for good", 3, model().also { advanceUntilIdle() }.recordings.size)
        File(folder.root, "shelf/voicewriter.added").delete()
        val updated = model(); advanceUntilIdle()
        assertEquals(4, updated.recordings.size)
        assertEquals(Medium.VOICEWRITER, updated.medium)
    }

    @Test fun aSoundFromElsewhereGoesOnTheMachine() = test { m ->
        m.pick(Medium.BROWN_WAX)
        loader = Loader { _, seconds, far -> far(0.5f); assertEquals("as long as the longest medium", 900, seconds); Brought("My song", ShortArray(200 * RATE) { 2_000 }, false) }
        m.bring(Uri.EMPTY); advanceUntilIdle()
        assertNull(m.bringing)
        assertEquals("My song", m.current?.name)
        assertEquals(Medium.BROWN_WAX, m.medium)
        assertEquals("all of it is kept", 200.0, m.current!!.seconds, 1e-6)
        assertEquals("wax holds three minutes", 180.0, m.length, 1e-6)
        assertEquals(m.recordings, model().also { advanceUntilIdle() }.recordings)
        m.arrivals.first()
    }

    @Test fun aSoundWithoutANameGetsOne() = test { m ->
        loader = Loader { _, _, _ -> Brought("", ShortArray(900 * RATE) { 2_000 }, true) }
        m.bring(Uri.EMPTY); advanceUntilIdle()
        assertEquals("Recording 1", m.current?.name)
        assertEquals("Only the first 15 minutes fit", m.messages.first().text)
    }

    @Test fun aFileThatCannotBeReadChangesNothing() = test { m ->
        m.bring(Uri.EMPTY); advanceUntilIdle()
        assertEquals("This file cannot be opened", m.messages.first().text)
        assertNull(m.bringing)
        assertEquals(4, m.recordings.size)
        assertEquals("Mary had a little lamb", m.current?.name)
    }

    @Test fun nothingComesInWhileItRecordsAndItCanBeStopped() = test { m ->
        loader = Loader { _, _, _ -> awaitCancellation() }
        m.bring(Uri.EMPTY); advanceUntilIdle()
        assertEquals(0f, m.bringing)
        m.stopBringing(); advanceUntilIdle()
        assertNull(m.bringing); assertEquals(4, m.recordings.size)
        ear.paused = 10; m.record(); advanceUntilIdle()
        m.bring(Uri.EMPTY); advanceUntilIdle()
        assertNull(m.bringing); assertEquals(Doing.RECORDING, m.doing)
    }

    @Test fun lengths() {
        assertEquals("40 seconds", PhonographModel.lengthOf(40))
        assertEquals("3 minutes", PhonographModel.lengthOf(180))
        assertEquals("4¾ minutes", PhonographModel.lengthOf(285))
    }
}
