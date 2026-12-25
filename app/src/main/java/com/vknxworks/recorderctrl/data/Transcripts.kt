package com.vknxworks.recorderctrl.data

import android.util.AtomicFile
import com.vknxworks.recorderctrl.data.crypto.DataKeyStore
import com.vknxworks.recorderctrl.data.crypto.SealedFile
import com.vknxworks.recorderctrl.data.crypto.isCurrent
import com.vknxworks.recorderctrl.data.crypto.openSealed
import com.vknxworks.recorderctrl.data.crypto.sealNew
import com.vknxworks.recorderctrl.transcribe.Transcript
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Transcripts, stored next to their recordings in RecorderCtrl's private folder as `<recording file>.transcript.json`.
 * Deleting a recording deletes its transcript too (see [Recordings.delete]).
 *
 * The files are encrypted at rest with the app's data key ([DataKeyStore], [SealedFile]). A transcript from before
 * encryption is still read, and is replaced by its encrypted copy when the app starts ([SealedFile.sealInPlace]);
 * without a data key nothing is written. An encrypted transcript that can't be opened is never overwritten: it shows in
 * [unreadable], and making the transcript again first moves it aside as `<recording file>.transcript.json.unreadable-<time>`.
 */
class Transcripts(private val recordings: Recordings, private val keys: DataKeyStore) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    /** Recording file name to its transcript's text, for searching the recordings list. */
    private val _search = MutableStateFlow<Map<String, String>>(emptyMap())
    val search: StateFlow<Map<String, String>> = _search

    private val _unreadable = MutableStateFlow<Set<String>>(emptySet())

    /** Recording file names whose transcript is encrypted and can't be opened right now (the key is missing, or the file is damaged). */
    val unreadable: StateFlow<Set<String>> = _unreadable

    private fun fileFor(recordingFile: String) = File(recordings.dir, recordingFile + SUFFIX)

    /**
     * Reads every transcript's text for search, and encrypts the ones from before encryption. Runs on a background
     * thread; the data key is fetched (or made) here too, never on the main thread.
     */
    suspend fun load() = withContext(Dispatchers.IO) {
        val before = synchronized(fileLock) { cleared }
        val dir = recordings.dir
        runCatching { restoreAside(dir) }
        val map = HashMap<String, String>()
        val bad = HashSet<String>()
        dir.listFiles().orEmpty()
            .filter { it.isFile && it.name.endsWith(SUFFIX) }
            .forEach { f ->
                val name = f.name.removeSuffix(SUFFIX)
                val t = read(f, migrate = true) { bad.add(name) }
                if (t != null) map[name] = t.fullText
            }
        synchronized(fileLock) {
            // Everything was deleted meanwhile.
            if (cleared != before) return@synchronized
            _search.value = map
            _unreadable.value = bad
        }
    }

    /** Tries the transcripts that couldn't be opened again. */
    suspend fun retry() {
        withContext(Dispatchers.IO) { keys.reset() }
        load()
    }

    private fun decode(plain: ByteArray): Transcript? =
        runCatching { json.decodeFromString(Transcript.serializer(), String(plain, Charsets.UTF_8)) }.getOrNull()

    /**
     * The transcript in [f], or null when there is none to use. [onUnreadable] is called when the file is encrypted and
     * can't be opened; the file is left exactly as it is. With [migrate] an ordinary file that reads fine is replaced
     * by its encrypted copy; if that fails for any reason the ordinary file stays in use.
     */
    private fun read(f: File, migrate: Boolean, onUnreadable: () -> Unit = {}): Transcript? {
        return synchronized(fileLock) {
            val bytes = runCatching { AtomicFile(f).readFully() }.getOrNull() ?: return null
            val sealed = SealedFile.isSealed(bytes)
            val plain = if (sealed) keys.openSealed(bytes) else bytes
            if (plain == null) {
                onUnreadable()
                return null
            }
            val t = decode(plain) ?: return null
            // From before encryption, or sealed with a key from before a new start: sealed with the one of today.
            if (migrate && !(sealed && keys.isCurrent(bytes))) runCatching {
                keys.sealNew(plain)?.let { SealedFile.writeAtomic(f, File(f.parentFile, f.name + SEAL_TMP), it) }
            }
            t
        }
    }

    /**
     * Puts back a transcript that was moved aside because it couldn't be opened, when it opens now and its recording
     * has no other transcript.
     */
    private fun restoreAside(dir: File) {
        dir.listFiles().orEmpty().filter { it.isFile && (SUFFIX + ASIDE) in it.name }.sortedByDescending { it.name }.forEach { aside ->
            synchronized(fileLock) {
                try {
                    val base = File(dir, aside.name.substringBeforeLast(ASIDE))
                    val recording = File(dir, base.name.removeSuffix(SUFFIX))
                    if (!base.exists() && recording.isFile) {
                        val bytes = aside.readBytes()
                        if (SealedFile.isSealed(bytes) && keys.openSealed(bytes)?.let(::decode) != null) aside.renameTo(base)
                    }
                } catch (e: Exception) {
                    // Left where it is.
                }
            }
        }
    }

    suspend fun get(r: Recording): Transcript? = withContext(Dispatchers.IO) {
        val f = fileFor(r.file)
        var bad = false
        val t = if (f.isFile) read(f, migrate = false) { bad = true } else null
        if (bad) _unreadable.update { it + r.file } else if (r.file in _unreadable.value) _unreadable.update { it - r.file }
        t
    }

    /** Saves [t], after a few tries when the phone's secure storage is busy: it took minutes to make. False: not saved. */
    suspend fun save(t: Transcript): Boolean {
        for (pause in listOf(0L, 1_000L, 4_000L, 15_000L)) {
            delay(pause)
            if (pause > 0) keys.reset()
            if (saveNow(t)) return true
            // Deleted meanwhile: there is nothing left to save it for.
            if (!has(t.recording)) return false
        }
        return false
    }

    /** The recording is still there. */
    private fun has(recordingFile: String) = File(recordings.dir, recordingFile).isFile

    private suspend fun saveNow(t: Transcript): Boolean = withContext(Dispatchers.IO) {
        synchronized(fileLock) {
            val base = fileFor(t.recording)
            // Looked at under the lock that deleting takes: a transcript never stays behind without its recording.
            if (!has(t.recording)) return@synchronized false
            val plain = runCatching { json.encodeToString(Transcript.serializer(), t).toByteArray(Charsets.UTF_8) }.getOrNull()
                ?: return@synchronized false
            val bytes = keys.sealNew(plain) ?: return@synchronized false
            // An encrypted transcript that can't be opened is kept aside, never overwritten.
            val old = if (base.isFile) runCatching { AtomicFile(base).readFully() }.getOrNull() else null
            if (old != null && SealedFile.isSealed(old) && keys.openSealed(old) == null && !moveAside(base)) return@synchronized false
            val f = AtomicFile(base)
            val out = runCatching { f.startWrite() }.getOrNull() ?: return@synchronized false
            try {
                out.write(bytes)
                f.finishWrite(out)
            } catch (e: Exception) {
                f.failWrite(out)
                return@synchronized false
            }
            _search.update { it + (t.recording to t.fullText) }
            _unreadable.update { it - t.recording }
            true
        }
    }

    /** Moves a transcript file out of the way without deleting it (or an earlier one set aside). False when that fails. */
    private fun moveAside(base: File): Boolean = try {
        var time = System.currentTimeMillis()
        while (File(base.parentFile, base.name + ASIDE + "-" + time).exists()) time++
        val aside = File(base.parentFile, base.name + ASIDE + "-" + time)
        base.renameTo(aside)
    } catch (e: Exception) {
        false
    }

    suspend fun delete(recordingFile: String) = withContext(Dispatchers.IO) {
        deleteFiles(recordings.dir, recordingFile)
        _search.update { it - recordingFile }
        _unreadable.update { it - recordingFile }
    }

    /** After [Recordings.deleteAll]: nothing of them stays in memory either. */
    fun clear() = synchronized(fileLock) {
        cleared++
        _search.value = emptyMap()
        _unreadable.value = emptySet()
    }

    private var cleared = 0

    companion object {
        const val SUFFIX = ".transcript.json"
        private const val SEAL_TMP = ".seal.tmp"
        private const val ASIDE = ".unreadable"

        /**
         * Held while a transcript file is read, written, encrypted in place or deleted, so encrypting an old transcript
         * can never undo a newer save or bring back a transcript that was just deleted.
         */
        val fileLock = Any()

        /** Whether a recording has a transcript (or one kept aside that can't be opened). Reads the folder. */
        fun hasAny(dir: File, recordingFile: String): Boolean {
            val prefix = recordingFile + SUFFIX
            return dir.listFiles().orEmpty().any { it.isFile && it.name.startsWith(prefix) && !it.name.endsWith(".new") }
        }

        /** True for a transcript file (or a temporary or set-aside copy of one), which isn't a recording. */
        fun isTranscriptFile(name: String) = name.contains(SUFFIX)

        /** Deletes a recording's transcript with every temporary or set-aside copy of it. */
        fun deleteFiles(dir: File, recordingFile: String) {
            synchronized(fileLock) {
                listOf("", ".new", ".bak", SEAL_TMP, ASIDE).forEach { File(dir, recordingFile + SUFFIX + it).delete() }
                val prefix = recordingFile + SUFFIX
                dir.listFiles().orEmpty().filter { it.isFile && it.name.startsWith(prefix) }.forEach { it.delete() }
            }
        }
    }
}
