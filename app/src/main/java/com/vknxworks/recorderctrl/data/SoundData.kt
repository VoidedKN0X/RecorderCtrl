package com.vknxworks.recorderctrl.data

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile

/** Whether there is any sound in a recording's file, looked up without Android's media reader, which can fail for a moment. */
object SoundData {
    /** False only when it's certain that nothing was recorded: no more than the headers. In doubt true. */
    fun inside(file: File): Boolean = try {
        RandomAccessFile(file, "r").use { f ->
            val head = ByteArray(minOf(f.length(), 64L * 1024).toInt()).also(f::readFully)
            when {
                head.isEmpty() -> false
                head.text(0) == "RIFF" -> f.length() > com.vknxworks.recorderctrl.record.WavFormat.HEADER_BYTES
                // The first two pages are headers.
                head.text(0) == "OggS" -> (0..head.size - 4).count { head.text(it) == "OggS" } > 2
                head.text(4) == "ftyp" -> mp4(f)
                else -> true
            }
        }
    } catch (e: IOException) {
        true
    }

    /** The sound is in the box "mdat"; what comes before it has its size in front. */
    private fun mp4(f: RandomAccessFile): Boolean {
        var at = 0L
        val length = f.length()
        while (at + 8 <= length) {
            f.seek(at)
            val size = f.readInt().toLong() and 0xFFFF_FFFFL
            val type = ByteArray(4).also(f::readFully).text(0)
            if (type == "mdat") return length > at + if (size == 1L) 16 else 8
            at += when {
                size == 1L && at + 16 <= length -> f.readLong().takeIf { it >= 16 } ?: return true
                size >= 8 -> size
                else -> return true
            }
        }
        return false
    }

    private fun ByteArray.text(at: Int) = if (at + 4 <= size) String(this, at, 4, Charsets.ISO_8859_1) else ""
}
