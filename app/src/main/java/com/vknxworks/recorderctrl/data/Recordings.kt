package com.vknxworks.recorderctrl.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.vknxworks.recorderctrl.data.crypto.DataKeyStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.File

/** One saved recording. The audio lives in RecorderCtrl's private storage as [file]. */
@Serializable
data class Recording(
    val id: Long,
    val file: String,
    val name: String,
    val createdAt: Long,
    /** 0: Android couldn't read it yet ([playable]). */
    val durationMs: Long,
    val sizeBytes: Long,
    val mime: String,
    /** Moments marked while recording (ms from the start), in order. */
    val bookmarks: List<Long> = emptyList(),
) {
    val playable: Boolean get() = durationMs > 0
}

/**
 * The recordings: audio files in the app's private folder (encrypted with the phone, invisible to other apps), and
 * a small index with their names and lengths. Other apps only get a recording when you share or save a copy.
 *
 * The index is encrypted at rest with the app's data key ([RecordingIndex]); the audio files are not (the player, the
 * decoder and other apps open them by path or link).
 */
class Recordings(private val context: Context, private val keys: DataKeyStore) {
    private val lock = Any()
    private var cleared = 0
    private val _list = MutableStateFlow<List<Recording>>(emptyList())
    val list: StateFlow<List<Recording>> = _list
    private val _loaded = MutableStateFlow(false)
    /** True once the recordings have been read at least once since the app started. */
    val loaded: StateFlow<Boolean> = _loaded

    val dir: File get() = File(context.filesDir, "recordings").apply { mkdirs() }
    private val index = RecordingIndex(context.filesDir, keys)
    // A lossless recording's header only has its sizes from a few seconds before it was cut off.
    private val parts by lazy { PartFiles(dir, ::durationOf, repair = { com.vknxworks.recorderctrl.record.WavFormat.repair(it) }) }

    private val _namesUnreadable = MutableStateFlow(false)
    /** The names and bookmarks can't be opened; the recordings themselves are all there. */
    val namesUnreadable: StateFlow<Boolean> = _namesUnreadable

    /** Told when something couldn't be saved or opened yet, and [retry] may help. */
    var onPending: () -> Unit = {}
    val pending: Boolean get() = synchronized(lock) { index.pending }

    fun file(r: Recording) = File(dir, r.file)

    /**
     * Reads the index, keeps recordings whose file is there, and recovers ones that were cut off (the app was
     * stopped while recording). [active] is the file being recorded right now, which is left alone.
     */
    suspend fun load(active: File? = null) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            // A recording interrupted by a crash or power loss: keep it if Android can still read it.
            parts.recover(active)
            read()
            _loaded.value = true
        }
        if (pending) onPending()
    }

    /** Asks the phone's secure storage again for the names that couldn't be opened, and saves what waits. */
    suspend fun retry() = withContext(Dispatchers.IO) {
        synchronized(lock) {
            keys.reset()
            read()
        }
    }

    private fun read() {
        _list.value = index.load(_list.value) { named ->
            val known = named.filter { File(dir, it.file).isFile }
            val names = known.map { it.file }.toSet()
            val found = dir.listFiles().orEmpty()
                .filter { it.isFile && !PartFiles.isPart(it.name) && !Transcripts.isTranscriptFile(it.name) && it.name !in names }
                .map { f -> PartFiles.startedAt(f).let { at -> Recording(at, f.name, f.nameWithoutExtension, at, 0L, f.length(), mimeOf(f.name)) } }
            // One that couldn't be read before is tried again.
            (known + found).map { r -> if (r.playable) r else measured(r) }.distinctBy { it.file }.sortedByDescending { it.createdAt }.ownIds()
        }
        _namesUnreadable.value = index.shut
    }

    /** [r] with the length Android reads now; 0 when it can't. */
    private fun measured(r: Recording): Recording {
        val d = durationOf(file(r)).coerceAtLeast(0)
        return if (d == 0L) r.copy(durationMs = 0) else r.copy(durationMs = d, sizeBytes = file(r).length(), bookmarks = r.bookmarks.filter { it in 0..d })
    }

    private fun change(f: (List<Recording>) -> List<Recording>) {
        val saved = synchronized(lock) {
            val next = f(_list.value).sortedByDescending { it.createdAt }
            _list.value = next
            index.write(next).also { _namesUnreadable.value = index.shut }
        }
        if (!saved) onPending()
    }

    /** A new file to record into; it gets its real name when the recording is saved. */
    fun newPartFile(ext: String, createdAt: Long): File = parts.new(ext, createdAt)

    /**
     * Adds a finished recording and returns it, also when Android can't read it now. Null when nothing was recorded, or
     * it couldn't get its name (looked at again at the next start). [stopped]: the recorder ended it cleanly.
     */
    suspend fun add(part: File, name: String, createdAt: Long, bookmarks: List<Long> = emptyList(), stopped: Boolean = true): Recording? = withContext(Dispatchers.IO) {
        val target = synchronized(lock) { parts.finish(part, stopped) } ?: return@withContext null
        val r = measured(Recording(createdAt, target.name, name, createdAt, 0L, target.length(), mimeOf(target.name), bookmarks.distinct().sorted()))
        // Not when everything was deleted meanwhile ("Forgot PIN?").
        var there = false
        change { l ->
            there = target.isFile
            if (there) l.filter { x -> x.file != r.file } + r else l
        }
        r.takeIf { there }
    }

    /**
     * Trims or cuts [r] into a new recording named [name] (the original stays as it is). Bookmarks move along.
     * Returns the new recording, or null when it couldn't be made (nothing is left behind then).
     */
    suspend fun edit(r: Recording, mode: com.vknxworks.recorderctrl.edit.EditMath.Mode, startMs: Long, endMs: Long, name: String): Recording? =
        withContext(Dispatchers.IO) {
            val before = synchronized(lock) { cleared }
            val now = System.currentTimeMillis().coerceAtLeast(r.createdAt + 1)
            val part = newPartFile(r.file.substringAfterLast('.', "m4a"), now)
            try {
                com.vknxworks.recorderctrl.edit.AudioEditor.edit(file(r), part, mode, startMs, endMs)
            } catch (e: Exception) {
                part.delete()
                return@withContext null
            }
            // A part of a recording never comes back after everything was deleted.
            if (synchronized(lock) { cleared } != before) {
                part.delete()
                return@withContext null
            }
            val marks = com.vknxworks.recorderctrl.edit.EditMath.mapBookmarks(mode, r.bookmarks, startMs, endMs)
            add(part, name.take(80), now, marks)
        }

    /** Renames a recording. The index is written (and encrypted) on a background thread, never on the screen's thread. */
    suspend fun rename(r: Recording, name: String) = withContext(Dispatchers.IO) {
        change { l -> l.map { if (it.id == r.id) it.copy(name = name.take(80)) else it } }
    }

    /** Deletes the recording and its transcript. */
    suspend fun delete(r: Recording) = withContext(Dispatchers.IO) {
        file(r).delete()
        Transcripts.deleteFiles(dir, r.file)
        change { l -> l.filter { it.id != r.id } }
    }

    /** Saves a copy to the phone's Recordings folder, where other apps can see it. Returns its uri. */
    suspend fun exportCopy(r: Recording): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val ext = r.file.substringAfterLast('.', "m4a")
            val v = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, safeName(r.name) + "." + ext)
                put(MediaStore.Audio.Media.MIME_TYPE, r.mime)
                put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_RECORDINGS + "/RecorderCtrl")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), v) ?: return@runCatching null
            try {
                resolver.openOutputStream(uri)?.use { out -> file(r).inputStream().use { it.copyTo(out) } } ?: error("no stream")
                resolver.update(uri, ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }, null, null)
                uri
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                null
            }
        }.getOrNull()
    }

    /** Removes everything, transcripts included ("Forgot PIN"). False when a file stayed. */
    suspend fun deleteAll(): Boolean = withContext(Dispatchers.IO) {
        synchronized(lock) { cleared++ }
        synchronized(Transcripts.fileLock) { dir.listFiles().orEmpty().forEach { it.delete() } }
        val names = synchronized(lock) {
            if (!index.deleteAll()) return@synchronized false
            _list.value = emptyList()
            _namesUnreadable.value = false
            true
        }
        names && dir.listFiles().isNullOrEmpty()
    }

    companion object {
        /** The list can't show two recordings with one id: a second one gets the next free one. */
        internal fun List<Recording>.ownIds(): List<Recording> {
            val used = mapTo(HashSet()) { it.id }
            val seen = HashSet<Long>()
            return map { r -> if (seen.add(r.id)) r else r.copy(id = generateSequence(r.id + 1) { it + 1 }.first { used.add(it) }.also(seen::add)) }
        }

        fun durationOf(f: File): Long = runCatching {
            MediaMetadataRetriever().use { m ->
                m.setDataSource(f.absolutePath)
                m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            }
        }.getOrDefault(0L)

        fun mimeOf(name: String): String = when (name.substringAfterLast('.').lowercase()) {
            "ogg", "opus" -> "audio/ogg"
            "m4a", "mp4", "aac" -> "audio/mp4"
            "wav" -> "audio/wav"
            else -> "audio/*"
        }

        /** A file name without characters other apps or file systems choke on. */
        fun safeName(name: String): String = name.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").trim().take(80).ifBlank { "Recording" }
    }
}
