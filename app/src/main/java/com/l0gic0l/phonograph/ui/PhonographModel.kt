package com.l0gic0l.phonograph.ui

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.l0gic0l.phonograph.audio.Ear
import com.l0gic0l.phonograph.audio.Filmer
import com.l0gic0l.phonograph.audio.Loader
import com.l0gic0l.phonograph.audio.Mouth
import com.l0gic0l.phonograph.core.Medium
import com.l0gic0l.phonograph.core.RATE
import com.l0gic0l.phonograph.core.STEP
import com.l0gic0l.phonograph.core.Stylus
import com.l0gic0l.phonograph.core.Wav
import com.l0gic0l.phonograph.core.clock
import com.l0gic0l.phonograph.core.cutOut
import com.l0gic0l.phonograph.core.fillGroove
import com.l0gic0l.phonograph.core.hills
import com.l0gic0l.phonograph.core.peak
import com.l0gic0l.phonograph.data.Idea
import com.l0gic0l.phonograph.data.Mark
import com.l0gic0l.phonograph.data.PrefsFile
import com.l0gic0l.phonograph.data.Recording
import com.l0gic0l.phonograph.data.Shelf
import com.l0gic0l.phonograph.data.Tab
import com.l0gic0l.phonograph.data.UiPrefs
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class Doing { NOTHING, RECORDING, PLAYING }

/** A line for the bar at the bottom, with something to [undo] if there is. [sound] is the file that is not needed once it has left. */
class Message(val text: String, val sound: String? = null, val undo: (() -> Unit)? = null)

/** Everything the screens show and do. State is written on the main thread, except [place], [level] and [speed], which the sound sets as it goes. */
class PhonographModel(
    private val folder: File,
    private val shared: File,
    private val ear: Ear,
    private val mouth: Mouth,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val now: () -> Long = System::currentTimeMillis,
    private val loader: Loader = Loader { _, _, _ -> throw IOException("This file cannot be opened") },
    private val filmer: Filmer = Filmer { _, _, _, _ -> throw IOException("This phone could not make the video") },
) : ViewModel() {
    private val shelf = Shelf(File(folder, "shelf"))
    private val prefsFile = PrefsFile(File(folder, "settings.json"))
    private val disk = Mutex()

    var prefs by mutableStateOf(prefsFile.load())
        private set
    var medium by mutableStateOf(Medium.VOICEWRITER)
        private set
    var recordings by mutableStateOf<List<Recording>>(emptyList())
        private set
    var current by mutableStateOf<Recording?>(null)
        private set
    var doing by mutableStateOf(Doing.NOTHING)
        private set

    /** The hills of the groove under the needle, one for every [STEP] samples. */
    var groove by mutableStateOf(FloatArray(0))
        private set

    /** How far along the needle is, in seconds. */
    var place by mutableDoubleStateOf(0.0)
        private set

    /** Loudness of this moment, 0 to 1. */
    var level by mutableFloatStateOf(0f)
        private set

    /** How fast the drum turns, 1 being right and less than 0 backwards. */
    var speed by mutableFloatStateOf(0f)
        private set

    /** What the governor is set to. */
    var governor by mutableFloatStateOf(1f)
        private set
    var backwards by mutableStateOf(false)
        private set

    /** Whether the recording itself is heard, and not the medium. */
    var clean by mutableStateOf(false)
        private set

    /** What Edison would have you say, while an idea is being tried. */
    var idea by mutableStateOf<Idea?>(null)
        private set

    /** How far a sound from elsewhere has been brought in, from 0 to 1, or null while there is none. */
    var bringing by mutableStateOf<Float?>(null)
        private set

    /** How far a video has been made, from 0 to 1, or null while there is none. */
    var filming by mutableStateOf<Float?>(null)
        private set
    private var film: Job? = null

    /** How far the shelf has been written into a backup, or read from one, from 0 to 1; null while it is not. */
    var packing by mutableStateOf<Float?>(null)
        private set
    var unpacking by mutableStateOf<Float?>(null)
        private set
    private val came = Channel<Unit>(Channel.CONFLATED)

    /** Tells when a sound from elsewhere stands on the machine. */
    val arrivals = came.receiveAsFlow()
    private var fetch: Job? = null

    /** How often the wax that is being recorded on was shaved. */
    private var thinner by mutableStateOf(0)
    val shaved: Int get() = if (doing == Doing.RECORDING) thinner else current?.shaved ?: 0

    private var newMarks by mutableStateOf<List<Mark>>(emptyList())

    /** The index slip of what is on the machine. */
    val slip: List<Mark> get() = if (doing == Doing.RECORDING) newMarks else current?.marks.orEmpty()

    private val said = Channel<Message>(Channel.BUFFERED)
    val messages = said.receiveAsFlow()

    /** The speed a finger gives the drum, or null while the motor has it. */
    @Volatile private var hand: Float? = null
    private var samples = ShortArray(0)
    private var job: Job? = null
    @Volatile private var stylus: Stylus? = null
    @Volatile private var stopping = false

    private val wished = Channel<Unit>(Channel.CONFLATED)

    /** Tells when a recording was asked for outside the app's own screens. They ask for the microphone and begin. */
    val wishes = wished.receiveAsFlow()

    private val opening = viewModelScope.launch {
        val all = withDisk { shelf.open() } ?: return@launch
        recordings = all
        if (current == null) all.firstOrNull()?.let { load(it) }
    }

    fun wishToRecord() {
        viewModelScope.launch { opening.join(); if (doing != Doing.RECORDING) wished.trySend(Unit) }
    }

    private suspend fun <T> withDisk(work: () -> T): T? = try {
        disk.withLock { withContext(io) { work() } }
    } catch (_: IOException) {
        said.trySend(Message("The phone's storage could not be used. Is it full?"))
        null
    }

    private fun keepList() {
        val all = recordings
        viewModelScope.launch { withDisk { shelf.save(all) } }
    }

    fun update(next: UiPrefs) {
        prefs = next
        viewModelScope.launch { withDisk { prefsFile.save(prefs) } }
    }

    /** Puts the same recording on another medium. While it plays, the sound changes under the needle. */
    fun pick(next: Medium) {
        if (doing == Doing.RECORDING || next == medium) return
        medium = next
        val old = stylus
        if (doing == Doing.PLAYING && old != null) stylus = needle(old.position)
        change(current?.id) { it.copy(medium = next.id) }
    }

    private fun needle(at: Double) = Stylus(samples, medium, if (prefs.wear) current?.playsOn(medium) ?: 0 else 0, prefs.surface.amount, at).also { it.clean = clean }

    private fun change(id: String?, how: (Recording) -> Recording) {
        val old = recordings.firstOrNull { it.id == id } ?: return
        val new = how(old)
        if (new == old) return
        recordings = recordings.map { if (it.id == id) new else it }
        if (current?.id == id) current = new
        keepList()
    }

    private suspend fun load(r: Recording) {
        val sound = withDisk { shelf.samples(r.id) } ?: return
        samples = sound
        groove = hills(sound)
        current = r
        medium = Medium.of(r.medium)
        place = 0.0
    }

    /** Takes a recording from the shelf, and plays it if asked to. */
    fun take(r: Recording, play: Boolean) {
        if (doing == Doing.RECORDING) return
        val before = job
        job = viewModelScope.launch {
            before?.cancel(); before?.join()
            if (current?.id != r.id) load(r)
            if (play && current?.id == r.id) { place = 0.0; playNow() }
        }
    }

    fun togglePlay() {
        when (doing) {
            Doing.RECORDING -> return
            Doing.PLAYING -> stop()
            Doing.NOTHING -> play()
        }
    }

    private fun play() {
        if (samples.isEmpty() || job?.isActive == true) return
        job = viewModelScope.launch { playNow() }
    }

    /** Plays to the end, or [until] a place in seconds. */
    private suspend fun playNow(until: Double = Double.MAX_VALUE) {
        val length = minOf(samples.size.toDouble() / RATE, medium.seconds.toDouble())
        // From the end it goes on at the other end.
        val from = if (backwards) (if (place <= 0.05) length else place) else (if (place >= length - 0.05) 0.0 else place)
        place = from
        stylus = needle(from * RATE)
        stopping = false
        doing = Doing.PLAYING
        var heard = 0.0
        try {
            mouth.speak(onSilenced = ::stop) { block ->
                val s = stylus ?: return@speak false
                val target = hand ?: if (stopping) 0f else governor * if (backwards) -1 else 1
                s.read(block, target.toDouble())
                heard += kotlin.math.abs(s.speed) * block.size / RATE
                Snapshot.withMutableSnapshot {
                    place = s.position / RATE
                    level = peak(block, 0, block.size)
                    speed = s.speed.toFloat()
                }
                !(stopping && s.speed == 0.0) && s.position / RATE < until && !(hand == null && s.atEnd(target.toDouble()))
            }
        } catch (_: IOException) {
            said.trySend(Message("The loudspeaker cannot be used right now"))
        } finally {
            rest()
        }
        // More than half of it heard counts as a play.
        if (prefs.wear && heard > length / 2) change(current?.id) { it.copy(plays = it.plays + (medium.id to it.playsOn(medium) + 1)) }
        if (!stopping && samples.size > medium.seconds.toLong() * RATE && place >= medium.seconds - 0.1) said.trySend(Message("${medium.label} holds no more than ${lengthOf(medium.seconds)}"))
    }

    private fun rest() {
        stylus = null
        clean = false
        hand = null
        doing = Doing.NOTHING
        level = 0f
        speed = 0f
    }

    /** Lets the drum run down, or ends a recording and keeps it. */
    fun stop() { stopping = true }

    /** Lets the clean recording be heard while it plays, to compare. */
    fun compare(on: Boolean) { clean = on && doing == Doing.PLAYING; stylus?.clean = clean }

    fun turnRound() { backwards = !backwards }

    fun govern(to: Float) { governor = to }

    /** A finger turns the drum at [by] times the right speed; null lets go. It starts to play if nothing did. */
    fun crank(by: Float?) {
        if (doing == Doing.RECORDING) return
        if (doing == Doing.NOTHING) {
            if (by == null || samples.isEmpty()) return
            play()
        }
        hand = by?.coerceIn(-3f, 3f)
    }

    /** Puts the needle somewhere else, [to] being a part of the whole. */
    fun seek(to: Float) {
        if (doing == Doing.RECORDING) return
        val at = to.coerceIn(0f, 1f) * minOf(samples.size.toDouble() / RATE, medium.seconds.toDouble())
        place = at
        stylus?.moveTo(at * RATE)
    }

    val length: Double get() = if (doing == Doing.RECORDING) place else minOf(current?.seconds ?: 0.0, medium.seconds.toDouble())

    fun tryIdea(i: Idea) {
        if (doing == Doing.RECORDING) return
        stop()
        idea = i
        medium = i.medium
    }

    fun forgetIdea() { idea = null }

    /** Marks this place on the index slip. */
    fun mark(tab: Tab) {
        fun List<Mark>.with(m: Mark) = if (any { it.tab == m.tab && kotlin.math.abs(it.at - m.at) < 0.3 }) this else (this + m).sortedBy { it.at }
        val m = Mark(place, tab)
        if (doing == Doing.RECORDING) newMarks = newMarks.with(m) else change(current?.id) { it.copy(marks = it.marks.with(m)) }
    }

    fun clearSlip() { if (doing == Doing.RECORDING) newMarks = emptyList() else change(current?.id) { it.copy(marks = emptyList()) } }

    /** Records until the medium is full or [stop] is called. The permission must have been given. */
    fun record() = record(null)

    /** Shaves the wax on the machine smooth and records on it again. The old sound is gone only once there is a new one, and then it can still come back. */
    fun shave() { current?.takeIf { medium.soft && it.shaved < Recording.MOST_SHAVES }?.let(::record) }

    private fun record(over: Recording?) {
        if (doing == Doing.RECORDING) return
        val before = job
        val on = medium
        val asked = idea
        job = viewModelScope.launch {
            before?.cancel(); before?.join()
            medium = on
            stopping = false
            newMarks = emptyList()
            doing = Doing.RECORDING
            thinner = if (over == null) 0 else over.shaved + 1
            val most = on.seconds * RATE
            // The hills are shown while they are cut, in steps the drawing can keep up with.
            var taken = ShortArray(10 * RATE)
            var size = 0
            val cut = FloatArray(most / STEP + 1)
            place = 0.0
            speed = 1f
            groove = FloatArray(0)
            var trouble = false
            try {
                ear.listen { block ->
                    if (size + block.size > taken.size) taken = taken.copyOf(minOf(taken.size * 2, most + 2 * RATE))
                    block.copyInto(taken, size)
                    val from = size / STEP
                    size += block.size
                    val full = size / STEP
                    for (i in from until minOf(full, cut.size)) cut[i] = peak(taken, i * STEP, (i + 1) * STEP)
                    Snapshot.withMutableSnapshot {
                        // The last moments are enough for the picture under the needle.
                        groove = cut.copyOf(minOf(full, cut.size))
                        place = size.toDouble() / RATE
                        level = peak(block, 0, block.size)
                    }
                    !stopping && size < most
                }
            } catch (_: IOException) {
                trouble = true
            } finally {
                rest()
            }
            keep(taken.copyOf(minOf(size, most)), on, asked, trouble, over)
        }
    }

    private suspend fun keep(sound: ShortArray, on: Medium, asked: Idea?, trouble: Boolean, over: Recording?) {
        if (sound.size < RATE / 3) {
            said.trySend(Message(if (trouble) "The microphone cannot be used right now" else "Too short to keep"))
            current?.let { load(it) }
            return
        }
        val full = sound.size >= on.seconds * RATE
        val loud = fillGroove(sound)
        // It may have another name by now, or be off the shelf.
        val old = over?.let { o -> recordings.firstOrNull { it.id == o.id } }
        val name = asked?.name ?: old?.name ?: nextName()
        val made = withDisk { shelf.add(loud, name, on, now()) }?.copy(marks = newMarks, shaved = (old?.shaved ?: -1) + 1)
        if (made == null) {
            current?.let { load(it) }
            return
        }
        if (old != null) withDisk { shelf.setAside(old.id) }
        recordings = listOf(made) + recordings.filter { it.id != old?.id }
        keepList()
        idea = null
        load(made)
        if (old != null) replaced(old, made, "“${old.name}” was shaved and recorded again")
        if (full) said.trySend(Message("${on.label} is full after ${lengthOf(on.seconds)}"))
        if (prefs.playBack) playNow()
    }

    /** Cuts the sound of a file on the phone into the medium on the machine, and puts it on the shelf. */
    fun bring(from: Uri) {
        if (doing == Doing.RECORDING) { tell("Finish the recording first"); return }
        val before = fetch
        fetch = viewModelScope.launch {
            before?.cancel(); before?.join()
            bringing = 0f
            try {
                val sound = withContext(io) { loader.load(from, Medium.entries.maxOf { it.seconds }) { bringing = it } }
                val loud = withContext(io) { fillGroove(sound.samples) }
                if (loud.size < RATE / 3) throw IOException("Too short to keep")
                val made = withDisk { shelf.add(loud, sound.name.ifEmpty { nextName() }, medium, now()) } ?: return@launch
                recordings = listOf(made) + recordings
                keepList()
                if (sound.cut) tell("Only the first ${lengthOf(sound.samples.size / RATE)} fit")
                take(made, false)
                came.trySend(Unit)
            } catch (e: IOException) {
                tell(e.message ?: "This file cannot be opened")
            } finally {
                bringing = null
            }
        }
    }

    fun stopBringing() { fetch?.cancel() }

    private fun nextName(): String {
        val taken = recordings.mapNotNull { Regex("""Recording (\d+)""").matchEntire(it.name)?.groupValues?.get(1)?.toIntOrNull() }
        return "Recording ${(taken.maxOrNull() ?: 0) + 1}"
    }

    fun rename(r: Recording, name: String) { if (name.isNotBlank()) change(r.id) { it.copy(name = name.trim().take(80)) } }

    /** As if it were cut again: nothing has worn it yet. */
    fun cutAfresh() {
        change(current?.id) { it.copy(plays = it.plays - medium.id) }
        stylus?.let { stylus = needle(it.position) }
    }

    /** Takes it off the shelf. The sound file goes only when the chance to undo has passed. */
    fun delete(r: Recording) {
        val at = recordings.indexOfFirst { it.id == r.id }
        if (at < 0) return
        if (current?.id == r.id) {
            stop()
            samples = ShortArray(0)
            groove = FloatArray(0)
            current = null
            place = 0.0
        }
        recordings = recordings - recordings[at]
        gone += r.id
        said.trySend(Message("“${r.name}” deleted", r.id) {
            gone -= r.id
            recordings = recordings.toMutableList().apply { add(at.coerceAtMost(size), r) }
            if (current == null) take(r, false)
        })
    }

    private val gone = mutableSetOf<String>()

    /** Called when [message] has left the screen, as nothing can be undone from then on. Without one it is for all of them. */
    fun settleDeletes(message: Message? = null) {
        val ids = if (message == null) gone.toList() else gone.filter { it == message.sound }
        if (ids.isEmpty()) return
        gone -= ids.toSet()
        keepList()
        viewModelScope.launch { withDisk { ids.forEach(shelf::delete) } }
    }

    /** Hands over the hills of [r] to be looked at, whether it is on the machine or not. */
    suspend fun hillsOf(r: Recording): FloatArray? = withDisk { hills(shelf.samples(r.id)) }

    /** Plays [r] between two places, in seconds. */
    fun listen(r: Recording, from: Double, to: Double) {
        if (doing == Doing.RECORDING) return
        val before = job
        job = viewModelScope.launch {
            before?.cancel(); before?.join()
            if (current?.id != r.id) load(r)
            if (current?.id != r.id) return@launch
            backwards = false
            place = from
            playNow(to)
        }
    }

    /** Keeps only what lies between two places of [r], in seconds. */
    fun trim(r: Recording, from: Double, to: Double) {
        if (doing == Doing.RECORDING) { tell("Finish the recording first"); return }
        if (to - from < 1 / 3.0) { tell("Too short to keep"); return }
        val before = job
        job = viewModelScope.launch {
            before?.cancel(); before?.join()
            val old = recordings.firstOrNull { it.id == r.id } ?: return@launch
            val new = withDisk { shelf.add(cutOut(shelf.samples(old.id), from, to), old.name, Medium.of(old.medium), old.madeAt).also { shelf.setAside(old.id) } }
                ?.copy(plays = old.plays, marks = old.marks.filter { it.at in from..to }.map { it.copy(at = it.at - from) }, shaved = old.shaved) ?: return@launch
            swap(old, new)
            replaced(old, new, "“${old.name}” is ${clock(new.seconds)} long now")
        }
    }

    /** Says that [new] has taken the place of [old], whose sound lies aside for as long as it can come back. */
    private fun replaced(old: Recording, new: Recording, words: String) {
        gone += old.id
        said.trySend(Message(words, old.id) {
            gone -= old.id
            viewModelScope.launch {
                val last = recordings.firstOrNull { it.id == new.id } ?: return@launch
                withDisk { shelf.bringBack(old.id) } ?: return@launch
                // A new name or medium stays.
                swap(last, old.copy(name = if (last.name == new.name) old.name else last.name, medium = last.medium, plays = if (last.shaved == old.shaved) last.plays else old.plays))
                withDisk { shelf.delete(new.id) }
            }
        })
    }

    private suspend fun swap(old: Recording, new: Recording) {
        recordings = recordings.map { if (it.id == old.id) new else it }
        keepList()
        if (current?.id == old.id) { stop(); load(new) }
    }

    /** Writes the whole shelf into what [to] opens. */
    fun backUp(to: () -> OutputStream?) {
        if (packing != null || unpacking != null) return
        val all = recordings
        viewModelScope.launch {
            packing = 0f
            try {
                disk.withLock { withContext(io) { shelf.pack(all, to() ?: throw IOException()) { packing = it } } }
                tell("${count(all.size)} backed up")
            } catch (_: IOException) {
                tell("The backup could not be written there")
            } catch (_: SecurityException) {
                tell("The backup could not be written there")
            } finally {
                packing = null
            }
        }
    }

    /** Puts what is in a backup back on the shelf. What is there already stays as it is. */
    fun restore(from: () -> InputStream?) {
        if (packing != null || unpacking != null) return
        viewModelScope.launch {
            unpacking = 0f
            try {
                // What was deleted a moment ago can still come back by itself.
                val here = recordings
                val new = disk.withLock { withContext(io) { shelf.unpack(from() ?: throw IOException("This file cannot be opened"), here) { unpacking = it } } }
                recordings = (new + recordings).sortedByDescending { it.madeAt }
                keepList()
                tell(if (new.isEmpty()) "Everything in it is on the shelf already" else "${count(new.size)} brought back")
            } catch (e: IOException) {
                tell(e.message ?: "This file cannot be opened")
            } catch (_: SecurityException) {
                tell("This file cannot be opened")
            } finally {
                unpacking = null
            }
        }
    }

    private fun count(n: Int) = if (n == 1) "1 recording" else "$n recordings"

    /** Writes the beginning of [r] as it sounds on every medium in turn, and hands over the file. */
    fun exportJourney(r: Recording, then: (File) -> Unit) {
        val surface = prefs.surface.amount
        write(r, "${Medium.inTime.first().year} to ${Medium.inTime.last().year}", then) { Stylus.journey(it, surface) }
    }

    /** Writes [r] as it sounds on its medium, and hands over the file. */
    fun export(r: Recording, then: (File) -> Unit) {
        val on = Medium.of(r.medium)
        val plays = if (prefs.wear) r.playsOn(on) else 0
        val surface = prefs.surface.amount
        write(r, on.label, then) { Stylus.render(it, on, plays, surface) }
    }

    /** Makes a video of the machine playing [r], with the pictures that [paint] gives for a number, the sound and its hills, and hands over the file. */
    fun exportFilm(r: Recording, paint: (Int, ShortArray, FloatArray) -> IntArray, then: (File) -> Unit) {
        if (filming != null) return
        val on = Medium.of(r.medium)
        val plays = if (prefs.wear) r.playsOn(on) else 0
        val surface = prefs.surface.amount
        film = viewModelScope.launch {
            filming = 0f
            try {
                val (groove, file) = withDisk { shelf.samples(r.id) to fresh(r, on.label, "mp4") } ?: return@launch
                val part = groove.copyOf(minOf(groove.size, MOST_FILM * RATE))
                // The storage stays free meanwhile, as this takes a while.
                withContext(io) {
                    val sound = Stylus.render(part, on, plays, surface)
                    val hills = hills(part)
                    filmer.film(file, sound, { paint(it, sound, hills) }) { filming = it }
                }
                if (minOf(groove.size, on.seconds * RATE) > MOST_FILM * RATE) tell("The video has the first ${lengthOf(MOST_FILM)}")
                then(file)
            } catch (e: IOException) {
                tell(e.message ?: "This phone could not make the video")
            } finally {
                filming = null
            }
        }
    }

    fun stopFilming() { film?.cancel() }

    /** A new file to share [r] in; what was shared before goes. */
    private fun fresh(r: Recording, how: String, ending: String): File {
        shared.deleteRecursively()
        shared.mkdirs()
        val safe = r.name.map { if (it.isLetterOrDigit() || it in " -_") it else ' ' }.joinToString("").trim().ifEmpty { "Recording" }
        return File(shared, "$safe ($how).$ending")
    }

    private fun write(r: Recording, how: String, then: (File) -> Unit, sound: (ShortArray) -> ShortArray) {
        viewModelScope.launch {
            // It would take the unfinished video with it.
            film?.cancelAndJoin()
            val file = withDisk { fresh(r, how, "wav").also { Wav.write(it, sound(shelf.samples(r.id))) } }
            if (file != null) then(file)
        }
    }

    fun tell(text: String) { said.trySend(Message(text)) }

    companion object {
        /** Seconds of the longest video; most apps that take videos want no more. */
        const val MOST_FILM = 60

        /** "40 seconds", "2½ minutes" */
        fun lengthOf(seconds: Int): String = when {
            seconds < 60 -> "$seconds seconds"
            seconds % 60 == 0 -> "${seconds / 60} minutes"
            else -> "${seconds / 60}${when (seconds % 60) { 15 -> "¼"; 30 -> "½"; 45 -> "¾"; else -> ":" + (seconds % 60).toString().padStart(2, '0') }} minutes"
        }
    }
}
