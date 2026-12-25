package com.vknxworks.recorderctrl.data

import com.vknxworks.recorderctrl.data.crypto.DataKeyStore
import com.vknxworks.recorderctrl.data.crypto.SealedFile
import com.vknxworks.recorderctrl.data.crypto.isCurrent
import com.vknxworks.recorderctrl.data.crypto.openSealed
import com.vknxworks.recorderctrl.data.crypto.sealNew
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

/**
 * The names, bookmarks and lengths of the recordings: `recordings.json` in [dir], encrypted at rest with the app's data
 * key ([DataKeyStore]) and never written unencrypted.
 *
 * The audio is there without it, so an index that can't be opened doesn't stop anything: the list is made from the
 * audio files, and the index waits. While the phone's secure storage only doesn't answer, nothing is written. When the
 * key is really lost, the index is kept aside under a name of its own at the first change, and a new one is begun.
 * Whatever opens again gives its names back. One call at a time.
 */
class RecordingIndex(private val dir: File, private val keys: DataKeyStore) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val file = File(dir, NAME)

    /** There is an index and it can't be opened. */
    var shut = false
        private set

    /** Something still has to be written, or an index may still open: worth trying again. */
    var pending = false
        private set

    private class Kept(val file: File, val list: List<Recording>)

    /**
     * [now] (what is known so far, from this run) with the names from every index that opens, and writes the result.
     * [rebuild] turns that into the full list, with the audio files that no index names.
     */
    fun load(now: List<Recording>, rebuild: (List<Recording>) -> List<Recording>): List<Recording> {
        val bytes = runCatching { file.readBytes() }.getOrNull()
        val own = bytes?.let(::decode)
        shut = own == null && file.exists()
        val kept = asides().mapNotNull { f -> runCatching { f.readBytes() }.getOrNull()?.let(::decode)?.let { Kept(f, it) } }
        val names = kept.fold(if (own == null) now else withNames(now, own)) { all, k -> withNames(all, k.list) }
        val all = rebuild(names)
        val upToDate = own == all && SealedFile.isSealed(bytes) && keys.isCurrent(bytes)
        if (shut) {
            // Written over it only at the first change ([write]).
            pending = keys.state == DataKeyStore.State.BUSY || pending
        } else if (!upToDate && (all.isNotEmpty() || bytes != null)) {
            write(all)
        } else {
            pending = false
        }
        if (!shut && !pending && kept.isNotEmpty() && runCatching { file.readBytes() }.getOrNull()?.let(::decode) == all) {
            kept.forEach { it.file.delete() }
        }
        return all
    }

    /** Saves [all], encrypted, in one step. False: nothing was written, and it has to be tried again. */
    fun write(all: List<Recording>): Boolean {
        pending = true
        val plain = json.encodeToString(ListSerializer(Recording.serializer()), all).toByteArray(Charsets.UTF_8)
        val sealed = keys.sealNew(plain) ?: return false
        if (shut) {
            if (!setAside()) return false
            shut = false
        }
        pending = runCatching { SealedFile.writeAtomic(file, File(dir, "$NAME.tmp"), sealed) }.isFailure
        return !pending
    }

    /** "Forgot PIN?" and the like: every index goes, also the ones that can't be opened. False when one stayed. */
    fun deleteAll(): Boolean {
        file.delete()
        File(dir, "$NAME.tmp").delete()
        asides().forEach { it.delete() }
        if (file.exists() || File(dir, "$NAME.tmp").exists() || asides().isNotEmpty()) return false
        shut = false
        pending = false
        return true
    }

    private fun decode(bytes: ByteArray): List<Recording>? {
        val plain = if (SealedFile.isSealed(bytes)) keys.openSealed(bytes) ?: return null else bytes
        return runCatching { json.decodeFromString(ListSerializer(Recording.serializer()), String(plain, Charsets.UTF_8)) }.getOrNull()
    }

    private fun asides(): List<File> = dir.listFiles().orEmpty().filter { it.isFile && it.name.startsWith(ASIDE) }.sortedByDescending { it.name }

    private fun setAside(): Boolean {
        var time = System.currentTimeMillis()
        while (File(dir, "$ASIDE-$time").exists()) time++
        return file.renameTo(File(dir, "$ASIDE-$time"))
    }

    companion object {
        const val NAME = "recordings.json"
        private const val ASIDE = "recordings.json.unreadable"

        /**
         * [now] with what [older] knows besides it, field by field: a name from [older] only replaces one that was made
         * from the file's name, never one that was chosen since; bookmarks of both; the length [now] has, which is newer.
         */
        internal fun withNames(now: List<Recording>, older: List<Recording>): List<Recording> {
            val byFile = older.associateBy { it.file }
            val have = now.mapTo(HashSet()) { it.file }
            return now.map { r -> byFile[r.file]?.let { merged(r, it) } ?: r } + older.filter { it.file !in have }
        }

        private fun merged(now: Recording, older: Recording) = now.copy(
            name = if (now.name == File(now.file).nameWithoutExtension) older.name else now.name,
            // One an earlier version made from the audio file has the time it ended.
            createdAt = minOf(now.createdAt, older.createdAt),
            durationMs = if (now.playable) now.durationMs else older.durationMs,
            bookmarks = (now.bookmarks + older.bookmarks).distinct().sorted(),
        )
    }
}
