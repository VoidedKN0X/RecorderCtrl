package com.vknxworks.recorderctrl.data

import java.io.File

/**
 * Recordings that have no name of their own yet, in [dir]: `rec_<time>.<ext>.part` while recording, and afterwards when
 * recording was cut off or Android couldn't read the file. [duration] is its length in ms, 0 when it can't be read.
 *
 * A recording is never deleted because it can't be read: it gets its name and is listed without a length. Only a file
 * with nothing but headers in it goes, and only when that is so at two starts (`.part.refused` after the first). A
 * recording never gets a name that another one has. One call at a time.
 */
class PartFiles(
    private val dir: File,
    private val duration: (File) -> Long,
    private val sound: (File) -> Boolean = SoundData::inside,
    private val repair: (File) -> Unit = {},
) {
    /** Refused in this run: a second look in the same run doesn't count. */
    private val refusedNow = HashSet<String>()

    /** A new file to record into. */
    fun new(ext: String, createdAt: Long): File = File(dir, free("rec_$createdAt", ext) + PART)

    /** At a start: names the recordings that were cut off, except [active], which is being recorded now. */
    fun recover(active: File?) {
        dir.listFiles().orEmpty().filter { isPart(it.name) && it.absolutePath != active?.absolutePath }.forEach { part ->
            mend(part)
            when {
                duration(part) > 0 || sound(part) -> name(part)
                part.length() == 0L -> part.delete()
                !part.name.endsWith(REFUSED) -> refuse(part)
                part.name !in refusedNow -> part.delete()
            }
        }
    }

    /**
     * Names a recording that just ended and gives its file, whether it can be read now or not. [stopped]: the recorder
     * ended it cleanly. Null: nothing was recorded, or it can't be named now; the file is looked at again at the next start.
     */
    fun finish(part: File, stopped: Boolean): File? {
        if (!stopped) mend(part)
        return when {
            part.length() == 0L -> { part.delete(); null }
            stopped || duration(part) > 0 || sound(part) -> name(part)
            else -> null
        }
    }

    /** The header of a lossless recording that didn't end well is behind. */
    private fun mend(part: File) {
        if (part.name.removeSuffix(REFUSED).endsWith(".wav$PART")) runCatching { repair(part) }
    }

    /** Null when it couldn't be renamed: it stays where it is. */
    private fun name(part: File): File? {
        val file = part.name.removeSuffix(REFUSED).removeSuffix(PART)
        val target = File(dir, file).takeIf { !it.exists() } ?: File(dir, free(file.substringBeforeLast('.'), file.substringAfterLast('.')))
        return target.takeIf { part.renameTo(it) }
    }

    private fun refuse(part: File) {
        val marked = File(dir, part.name + REFUSED)
        if (!marked.exists() && part.renameTo(marked)) refusedNow += marked.name
    }

    /** `<base>.<ext>`, or with -2, -3 when a recording, finished or not, has that name. */
    private fun free(base: String, ext: String): String =
        generateSequence(1) { it + 1 }.map { if (it == 1) "$base.$ext" else "$base-$it.$ext" }
            .first { n -> listOf("", PART, PART + REFUSED).none { File(dir, n + it).exists() } }

    companion object {
        private val TIME = Regex("rec_(\\d{1,18})[.-].*")

        /** When recording [file] began: in its name, or else when it was last written. */
        fun startedAt(file: File): Long = TIME.matchEntire(file.name)?.groupValues?.get(1)?.toLong() ?: file.lastModified()

        private const val PART = ".part"
        private const val REFUSED = ".refused"

        fun isPart(name: String) = name.endsWith(PART) || name.endsWith(PART + REFUSED)
    }
}
