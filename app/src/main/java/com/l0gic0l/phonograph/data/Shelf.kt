package com.l0gic0l.phonograph.data

import com.l0gic0l.phonograph.core.Medium
import com.l0gic0l.phonograph.core.RATE
import com.l0gic0l.phonograph.core.Tune
import com.l0gic0l.phonograph.core.Wav
import com.l0gic0l.phonograph.core.hills
import com.l0gic0l.phonograph.core.outline
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** What the two tabs of the Voicewriter put on its index slip for the typist. */
@Serializable
enum class Tab(val letter: String, val label: String) { LENGTH("L", "Length"), CORRECTION("C", "Correction") }

/** A mark on the index slip, [at] so many seconds into the recording. */
@Serializable
data class Mark(val at: Double, val tab: Tab)

/** A recording on the shelf. What was heard is kept clean in a file; [medium] is only what it was last put on. */
@Serializable
data class Recording(
    val id: String,
    val name: String,
    /** Milliseconds since 1970, or 0 for the tunes that came with the app. */
    val madeAt: Long,
    val medium: String,
    val seconds: Double,
    val outline: List<Int>,
    /** How often it was played on each medium since it was last cut afresh. */
    val plays: Map<String, Int> = emptyMap(),
    /** The index slip, from the front to the end. */
    val marks: List<Mark> = emptyList(),
    /** How often the wax was shaved to record on it again. */
    val shaved: Int = 0,
) {
    fun playsOn(m: Medium) = plays[m.id] ?: 0

    companion object {
        /** After so many times the wax is too thin. The app's own number; a real blank lasted longer. */
        const val MOST_SHAVES = 10
    }
}

private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

/** Writes a file in one move, so that a phone that dies meanwhile leaves the old one whole. */
private fun File.replaceWith(text: String) {
    parentFile?.mkdirs()
    val next = File(parentFile, "$name.new")
    next.writeText(text)
    Files.move(next.toPath(), toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
}

/** The recordings on disk: a list, and one WAV file for each. Not for the main thread. */
class Shelf(private val folder: File) {
    private val list = File(folder, "shelf.json")

    /** Puts the app's own tunes there the first time. */
    @Synchronized
    fun open(): List<Recording> {
        folder.mkdirs()
        // Nobody can undo any more what was cut before the app was closed.
        folder.listFiles { f -> f.extension == "aside" }.orEmpty().forEach { it.delete() }
        val new = !list.exists()
        if (new) save(Tune.entries.map { add(it.samples(), it.title, it.medium, 0) })
        // A shelf from before the Voicewriter gets its tune once, and may lose it again.
        val greeted = File(folder, "voicewriter.added")
        val greeting = if (new || greeted.exists()) emptyList() else Tune.MORNING.let { listOf(add(it.samples(), it.title, it.medium, 0)) }
        val known = try {
            json.decodeFromString<List<Recording>>(list.readText())
        } catch (_: SerializationException) {
            // A list that cannot be read is set aside, and the sound files are listed anew.
            list.renameTo(File(folder, "shelf.broken.json"))
            emptyList()
        }
        val found = known.filter { fileOf(it.id).exists() }
        val lost = folder.listFiles { f -> f.extension == "wav" }.orEmpty().filter { f -> (known + greeting).none { it.id == f.nameWithoutExtension } }.sortedByDescending { it.lastModified() }
        val all = greeting + lost.mapNotNull(::recover) + found
        if (all != known) save(all)
        greeted.createNewFile()
        return all
    }

    private fun recover(file: File): Recording? = try {
        val samples = Wav.read(file)
        Recording(file.nameWithoutExtension, "Recovered recording", file.lastModified(), Medium.BROWN_WAX.id, samples.size.toDouble() / RATE, outline(hills(samples)))
    } catch (_: IOException) {
        null
    }

    /** Writes the sound; the caller adds the result to the list and saves that. */
    fun add(samples: ShortArray, name: String, medium: Medium, madeAt: Long): Recording {
        folder.mkdirs()
        val id = UUID.randomUUID().toString()
        Wav.write(fileOf(id), samples)
        return Recording(id, name, madeAt, medium.id, samples.size.toDouble() / RATE, outline(hills(samples)))
    }

    @Synchronized
    fun save(all: List<Recording>) = list.replaceWith(json.encodeToString(all))

    fun samples(id: String): ShortArray = Wav.read(fileOf(id))

    fun delete(id: String) { fileOf(id).delete(); asideOf(id).delete() }

    /** Takes the sound out of the way until the chance to undo has passed. */
    fun setAside(id: String) { fileOf(id).renameTo(asideOf(id)) }

    fun bringBack(id: String) { asideOf(id).renameTo(fileOf(id)) }

    /** Writes [all] with their sounds into one ZIP file, the list first. Tells [onFar] from 0 to 1 how far it is. */
    fun pack(all: List<Recording>, to: OutputStream, onFar: (Float) -> Unit) = ZipOutputStream(to).use { zip ->
        zip.setLevel(Deflater.BEST_SPEED)
        val there = all.filter { fileOf(it.id).exists() }
        zip.putNextEntry(ZipEntry(LIST))
        zip.write(json.encodeToString(there).toByteArray())
        there.forEachIndexed { i, r ->
            zip.putNextEntry(ZipEntry("${r.id}.wav"))
            fileOf(r.id).inputStream().use { it.copyTo(zip) }
            onFar((i + 1f) / there.size)
        }
    }

    /**
     * Puts the recordings of such a file on the shelf and gives them back, all but those among [here]. The caller adds
     * them to the list. The file may come from anywhere, so nothing in it is taken at its word: names of files are
     * not used, sounds are measured anew, and what is no sound is passed over.
     */
    fun unpack(from: InputStream, here: List<Recording>, onFar: (Float) -> Unit): List<Recording> = ZipInputStream(from).use { zip ->
        if (zip.nextEntry?.name != LIST) throw IOException(NO_BACKUP)
        val told = try { json.decodeFromString<List<Recording>>(zip.upTo(MOST_LIST).decodeToString()) } catch (e: IllegalArgumentException) { throw IOException(NO_BACKUP, e) }.associateBy { it.id }
        val had = here.map { it.id }.toMutableSet()
        val out = HashMap<String, Recording>()
        var seen = 0
        while (true) {
            val e = zip.nextEntry ?: break
            onFar(++seen / told.size.coerceAtLeast(seen).toFloat())
            val r = told[e.name.removeSuffix(".wav")] ?: continue
            // The app's own tunes have other ids on every phone.
            if (r.id in had || r.madeAt == 0L && here.any { it.madeAt == 0L && it.name == r.name }) continue
            val samples = try { Wav.read(zip.upTo(MOST_SOUND)) } catch (_: IOException) { continue }
            if (samples.isEmpty()) continue
            had += r.id
            val id = if (ID.matches(r.id)) r.id else UUID.randomUUID().toString()
            folder.mkdirs()
            Wav.write(fileOf(id), samples)
            val seconds = samples.size.toDouble() / RATE
            out[r.id] = Recording(id, r.name.trim().take(80).ifEmpty { "Recording" }, r.madeAt, Medium.of(r.medium).id, seconds, outline(hills(samples)), r.plays.filterValues { it > 0 }, r.marks.filter { it.at in 0.0..seconds }, r.shaved.coerceIn(0, Recording.MOST_SHAVES))
        }
        told.keys.mapNotNull(out::get)
    }

    private fun InputStream.upTo(most: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val block = ByteArray(64 * 1024)
        while (true) {
            val n = read(block)
            if (n < 0) return out.toByteArray()
            if (out.size() + n > most) throw IOException(NO_BACKUP)
            out.write(block, 0, n)
        }
    }

    private companion object {
        const val LIST = "shelf.json"
        const val NO_BACKUP = "This is not a backup of Needle"
        const val MOST_LIST = 20_000_000
        /** A little more than the longest recording takes. */
        const val MOST_SOUND = 60_000_000
        val ID = Regex("[0-9a-fA-F-]{36}")
    }

    private fun asideOf(id: String) = File(folder, "$id.aside")

    private fun fileOf(id: String) = File(folder, "$id.wav")
}

/** The settings on disk. */
class PrefsFile(private val file: File) {
    fun load(): UiPrefs = try {
        if (file.exists()) json.decodeFromString(file.readText()) else UiPrefs()
    } catch (_: SerializationException) {
        UiPrefs()
    } catch (_: IOException) {
        UiPrefs()
    }

    fun save(prefs: UiPrefs) = file.replaceWith(json.encodeToString(prefs))
}
