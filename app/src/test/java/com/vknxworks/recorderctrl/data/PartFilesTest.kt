package com.vknxworks.recorderctrl.data

import com.vknxworks.recorderctrl.record.WavFormat
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.file.Files

/** A recording is never deleted because it can't be read, and never replaced by another. */
class PartFilesTest {
    private lateinit var dir: File
    /** Android's media reader answers. */
    private var reads = false

    @Before fun setUp() { dir = Files.createTempDirectory("parts").toFile() }
    @After fun tearDown() { dir.deleteRecursively() }

    private fun start() = PartFiles(dir, { if (reads) 1_000L else 0L }, { "sound" in it.readText() })
    private fun put(name: String, text: String) = File(dir, name).apply { writeText(text) }
    private fun files() = dir.listFiles()!!.associate { it.name to it.readText() }

    @Test fun aCutOffRecordingWithSoundIsKeptAlsoWhenItCannotBeRead() {
        put("rec_1.m4a.part", "sound 1")
        start().recover(null)
        assertEquals(mapOf("rec_1.m4a" to "sound 1"), files())
    }

    @Test fun nothingButHeadersGoesAfterTwoStarts() {
        put("rec_1.m4a.part", "header")
        start().apply { recover(null); recover(null) }
        assertEquals(setOf("rec_1.m4a.part.refused"), files().keys)
        start().recover(null)
        assertEquals(emptySet<String>(), files().keys)
    }

    @Test fun aRefusedOneThatCanBeReadAfterAllGetsItsName() {
        put("rec_1.m4a.part.refused", "header")
        reads = true
        start().recover(null)
        assertEquals(setOf("rec_1.m4a"), files().keys)
    }

    @Test fun anEmptyFileGoesAtOnceAndTheActiveOneStays() {
        put("rec_1.m4a.part", "")
        val active = put("rec_2.m4a.part", "")
        start().recover(active)
        assertEquals(setOf("rec_2.m4a.part"), files().keys)
    }

    @Test fun anotherRecordingIsNeverReplaced() {
        put("rec_1.m4a", "sound old")
        put("rec_1.m4a.part", "sound new")
        start().recover(null)
        assertEquals(mapOf("rec_1.m4a" to "sound old", "rec_1-2.m4a" to "sound new"), files())
        assertEquals("rec_1-3.m4a.part", start().new("m4a", 1).name)
        assertEquals("rec_1.wav.part", start().new("wav", 1).name)
    }

    @Test fun aFinishedRecordingIsAlwaysKept() {
        assertEquals("rec_1.m4a", start().finish(put("rec_1.m4a.part", "anything"), stopped = true)?.name)
        assertEquals("rec_2.m4a", start().finish(put("rec_2.m4a.part", "sound"), stopped = false)?.name)
        assertNull(start().finish(put("rec_3.m4a.part", ""), stopped = true))
        assertNull("nothing recorded", start().finish(put("rec_4.m4a.part", "header"), stopped = false))
        assertEquals(setOf("rec_1.m4a", "rec_2.m4a", "rec_4.m4a.part"), files().keys)
    }

    @Test fun theTimeComesFromTheNameAndEveryRecordingHasItsOwnId() {
        assertEquals(1700000000000L, PartFiles.startedAt(File("rec_1700000000000.m4a")))
        assertEquals(1700000000000L, PartFiles.startedAt(File("rec_1700000000000-2.wav")))
        val other = put("other.m4a", "x").apply { setLastModified(5_000) }
        assertEquals(5_000L, PartFiles.startedAt(other))
        fun rec(id: Long, file: String) = Recording(id, file, file, id, 1, 1, "audio/mp4")
        with(Recordings) {
            val list = listOf(rec(3, "a"), rec(3, "b"), rec(3, "c"), rec(4, "d")).ownIds()
            assertEquals(listOf(3L, 5L, 6L, 4L), list.map { it.id })
            assertEquals("stays as it is from then on", list, list.ownIds())
        }
    }

    @Test fun soundIsFoundWithoutAndroid() {
        fun has(vararg parts: ByteArray) = SoundData.inside(File(dir, "x").apply { writeBytes(parts.fold(ByteArray(0)) { a, b -> a + b }) })
        fun box(type: String, size: Int, body: Int) = ByteBuffer.allocate(8 + body).putInt(size).put(type.toByteArray()).array()
        val some = ByteArray(10)
        assertFalse(has())
        assertFalse(has(WavFormat.header(48_000, 1, 0)))
        assertTrue(has(WavFormat.header(48_000, 1, 0), some))
        // As Android leaves an .m4a that was cut off: room for the index, and "????" where the size comes.
        val ftyp = box("ftyp", 24, 16)
        val free = box("free", 100, 92)
        assertFalse(has(ftyp))
        assertFalse(has(ftyp, free, box("mdat", 0x3F3F3F3F, 0)))
        assertTrue(has(ftyp, free, box("mdat", 0x3F3F3F3F, 0), some))
        assertFalse(has(ftyp, box("mdat", 1, 8)))
        assertTrue(has(ftyp, box("mdat", 1, 8), some))
        val page = "OggS".toByteArray() + some
        assertFalse(has(page, page))
        assertTrue(has(page, page, page))
        assertTrue("unknown: kept", has(some))
    }

    /** Also when the service was ended by Android: the header is only behind when it didn't stop cleanly. */
    @Test fun aLosslessOneThatDidntStopCleanlyIsRepairedFirst() {
        val repaired = mutableListOf<String>()
        val parts = PartFiles(dir, { 0L }, { "sound" in it.readText() }, { repaired += it.name })
        parts.finish(put("rec_1.wav.part", "sound"), stopped = true)
        assertEquals(emptyList<String>(), repaired)
        parts.finish(put("rec_2.wav.part", "sound"), stopped = false)
        parts.finish(put("rec_3.m4a.part", "sound"), stopped = false)
        assertEquals(listOf("rec_2.wav.part"), repaired)
        assertEquals(setOf("rec_1.wav", "rec_2.wav", "rec_3.m4a"), files().keys)
    }
}
