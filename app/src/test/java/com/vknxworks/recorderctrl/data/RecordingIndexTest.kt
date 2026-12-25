package com.vknxworks.recorderctrl.data

import com.vknxworks.recorderctrl.data.crypto.DataKeyStore
import com.vknxworks.recorderctrl.data.crypto.KeyWrapper
import com.vknxworks.recorderctrl.data.crypto.SealedFile
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files

/** Names that can't be opened never stop the recordings, are never written over, and come back. */
class RecordingIndexTest {
    private lateinit var dir: File
    private val file get() = File(dir, "recordings.json")
    /** The audio files that are there. */
    private val audio = mutableSetOf("a.m4a", "b.m4a")

    private class Phone : KeyWrapper {
        var now = 0
        val dead = mutableSetOf<Int>()
        var busy = false
        override fun wrap(plain: ByteArray) = if (busy) throw IOException("busy") else plain.reversedArray() + (++now).toByte()
        override fun unwrap(wrapped: ByteArray): ByteArray = when {
            busy -> throw IOException("busy")
            wrapped.last().toInt() in dead -> error("dead")
            else -> wrapped.dropLast(1).reversed().toByteArray()
        }
        override fun isBusy(error: Throwable) = error is IOException
        fun kill() { dead += 1..now }
    }

    private val phone = Phone()
    private lateinit var keys: DataKeyStore

    @Before fun setUp() { dir = Files.createTempDirectory("recorder").toFile() }
    @After fun tearDown() { dir.deleteRecursively() }

    private fun rec(file: String, name: String) = Recording(file.hashCode().toLong(), file, name, 1, 1, 1, "audio/mp4")
    private fun rebuild(named: List<Recording>): List<Recording> {
        val known = named.filter { it.file in audio }
        return (known + audio.filter { f -> known.none { it.file == f } }.map { rec(it, it.substringBefore('.')) }).sortedBy { it.file }
    }

    private fun start(): Pair<RecordingIndex, List<Recording>> {
        keys = DataKeyStore(dir, phone)
        val index = RecordingIndex(dir, keys)
        return index to index.load(emptyList(), ::rebuild)
    }

    private fun List<Recording>.names() = map { it.name }
    private fun asides() = dir.listFiles()!!.filter { it.name.startsWith("recordings.json.unreadable") }
    private fun named() = start().let { (i, _) -> assertTrue(i.write(listOf(rec("a.m4a", "Interview"), rec("b.m4a", "Song")))) }

    @Test fun namesAreKeptAndEncrypted() {
        named()
        assertTrue(SealedFile.isSealed(file))
        assertEquals(listOf("Interview", "Song"), start().second.names())
        assertFalse(start().first.pending)
    }

    @Test fun aLostKeyLeavesTheIndexUntilSomethingChangesAndTheNamesComeBack() {
        named()
        val before = file.readBytes()
        phone.kill()
        val (index, list) = start()
        assertTrue(index.shut)
        assertEquals("the recordings are all there", listOf("a", "b"), list.names())
        assertArrayEquals(before, file.readBytes())

        assertTrue(index.write(list.map { if (it.file == "b.m4a") it.copy(name = "New name") else it }))
        assertFalse(index.shut)
        assertTrue(SealedFile.isSealed(file))
        assertArrayEquals(before, asides().single().readBytes())
        assertEquals(listOf("a", "New name"), start().second.names())

        phone.dead.clear()
        assertEquals("a name chosen since stays", listOf("Interview", "New name"), start().second.names())
        assertTrue(asides().isEmpty())
        assertEquals(listOf("Interview", "New name"), start().second.names())
    }

    @Test fun whileThePhoneIsBusyNothingIsWrittenAndNothingIsLost() {
        named()
        val before = file.readBytes()
        phone.busy = true
        val (index, list) = start()
        assertTrue(index.shut && index.pending)
        audio += "c.m4a"
        val more = list + rec("c.m4a", "Made meanwhile")
        assertFalse(index.write(more))
        assertArrayEquals(before, file.readBytes())
        assertTrue(asides().isEmpty())

        phone.busy = false
        keys.reset()
        assertEquals(listOf("Interview", "Song", "Made meanwhile"), index.load(more, ::rebuild).names())
        assertFalse(index.shut || index.pending)
        assertEquals(listOf("Interview", "Song", "Made meanwhile"), start().second.names())
    }

    @Test fun aFirstRecordingWithoutAKeyIsNeverWrittenUnencrypted() {
        phone.busy = true
        val (index, list) = start()
        assertFalse(index.write(list))
        assertTrue(index.pending)
        assertFalse(file.exists())
    }

    @Test fun anIndexFromAnEarlierVersionIsReadAndEncrypted() {
        named()
        phone.kill()
        // Set aside by an earlier version, which went on unencrypted.
        file.renameTo(File(dir, "recordings.json.unreadable"))
        file.writeText("""[{"id":1,"file":"a.m4a","name":"Plain","createdAt":1,"durationMs":1,"sizeBytes":1,"mime":"audio/mp4"}]""")
        assertEquals(listOf("Plain", "b"), start().second.names())
        assertTrue(SealedFile.isSealed(file))
        assertEquals(1, asides().size)
        phone.dead.clear()
        assertEquals(listOf("Plain", "Song"), start().second.names())
        assertTrue(asides().isEmpty())
    }

    @Test fun whatEitherIndexKnowsIsKeptFieldByField() {
        val older = rec("a.m4a", "Interview").copy(createdAt = 5, durationMs = 9, bookmarks = listOf(100, 300))
        val now = rec("a.m4a", "a").copy(createdAt = 8, durationMs = 7, bookmarks = listOf(200, 300))
        val all = older.copy(durationMs = 7, bookmarks = listOf(100, 200, 300))
        assertEquals(listOf(all), RecordingIndex.withNames(listOf(now), listOf(older)))
        assertEquals("no length yet", listOf(all.copy(durationMs = 9)), RecordingIndex.withNames(listOf(now.copy(durationMs = 0)), listOf(older)))
        assertEquals("a name chosen since stays", listOf(all.copy(name = "New")), RecordingIndex.withNames(listOf(now.copy(name = "New")), listOf(older)))
    }

    @Test fun aDamagedIndexIsKept() {
        named()
        val bad = file.readBytes().dropLast(4).toByteArray()
        file.writeBytes(bad)
        val (index, list) = start()
        assertTrue(index.shut)
        assertArrayEquals(bad, file.readBytes())
        assertTrue(index.write(list))
        assertArrayEquals(bad, asides().single().readBytes())
    }

    /** "Forgot PIN?" must not take the lock off while names or bookmarks are still there. */
    @Test fun deletingAllSaysWhenSomethingStayed() {
        named()
        val aside = File(dir, "recordings.json.unreadable-1").apply { mkdir(); File(this, "x").writeText("in the way") }
        val index = start().first
        assertTrue("a folder isn't one of them", index.deleteAll())
        named()
        assertTrue(aside.deleteRecursively())
        assertTrue(dir.setWritable(false))
        try {
            assertFalse("the folder can still be written to", runCatching { File(dir, "x").createNewFile() }.getOrDefault(false))
            assertFalse(index.deleteAll())
        } finally { dir.setWritable(true) }
        assertTrue(file.exists())
        assertTrue(index.deleteAll())
        assertFalse(file.exists())
    }
}
