package com.vknxworks.recorderctrl.data

import android.content.ContextWrapper
import com.vknxworks.recorderctrl.data.crypto.DataKeyStore
import com.vknxworks.recorderctrl.data.crypto.KeyWrapper
import com.vknxworks.recorderctrl.transcribe.Segment
import com.vknxworks.recorderctrl.transcribe.Transcript
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** "Forgot PIN?" and deleting, with a transcript or recording still on its way to the disk. */
class ForgetSealedTest {
    /** The secure chip's stand-in; [hold] makes it slow at the next key it opens or closes. */
    private class Hardware : KeyWrapper {
        @Volatile var hold: CountDownLatch? = null
        val asked = CountDownLatch(1)
        private fun pause() { hold?.let { asked.countDown(); it.await(10, TimeUnit.SECONDS) } }
        override fun wrap(plain: ByteArray): ByteArray { pause(); return plain.reversedArray() }
        override fun unwrap(wrapped: ByteArray): ByteArray { pause(); return wrapped.reversedArray() }
    }

    private lateinit var top: File

    @Before fun setUp() { top = Files.createTempDirectory("recorder").toFile() }
    @After fun tearDown() { top.deleteRecursively() }

    /** One start of the app. */
    private inner class Run(val hw: Hardware = Hardware()) {
        val keys = DataKeyStore(top, hw)
        val recordings = Recordings(object : ContextWrapper(null) { override fun getFilesDir() = top }, keys)
        val transcripts = Transcripts(recordings, keys)

        suspend fun record(at: Long): Recording {
            val part = recordings.newPartFile("m4a", at).apply { writeText("sound") }
            return recordings.add(part, "Name $at", at)!!
        }

        suspend fun forget() = forgetSealed(keys, {
            if (!recordings.deleteAll()) throw IOException()
            transcripts.clear()
        })
    }

    private fun transcript(r: Recording) = Transcript(recording = r.file, language = "en", model = "small", createdAt = 1, segments = listOf(Segment(0, 1000, "spoken")))
    private fun left() = top.walk().filter { it.isFile }.map { it.name }.toList()

    @Test fun everythingAndTheKeyGoAndWhatComesAfterOpensAgain() = runBlocking {
        val run = Run()
        val r = run.record(1000)
        assertTrue(run.transcripts.save(transcript(r)))
        assertTrue(run.forget())
        assertEquals(emptyList<String>(), left())
        assertTrue(run.transcripts.search.value.isEmpty())

        val next = run.record(2000)
        assertTrue(run.transcripts.save(transcript(next)))
        val again = Run()
        again.recordings.load()
        assertEquals(listOf("Name 2000"), again.recordings.list.value.map { it.name })
        assertEquals("spoken", again.transcripts.get(next)!!.segments.single().text)
    }

    @Test fun aTranscriptSavedAfterItsRecordingWentIsNotKept() = runBlocking {
        val run = Run()
        val r = run.record(1000)
        run.recordings.delete(r)
        assertFalse(withTimeout(900) { run.transcripts.save(transcript(r)) })
        assertTrue(left().none { "transcript" in it })
    }

    @Test fun aTranscriptBeingSavedDuringTheResetGoesToo() = runBlocking {
        val r = Run().record(1000)
        val run = Run()
        val go = CountDownLatch(1)
        run.hw.hold = go
        val save = async(Dispatchers.IO) { run.transcripts.save(transcript(r)) }
        assertTrue(run.hw.asked.await(5, TimeUnit.SECONDS))
        val forget = async(Dispatchers.IO) { run.forget() }
        go.countDown()
        assertTrue(withTimeout(20_000) { forget.await() })
        withTimeout(20_000) { save.await() }
        assertEquals(emptyList<String>(), left())
        assertNull(run.transcripts.search.value[r.file])
    }

    @Test fun aFolderThatStaysKeepsTheKey() = runBlocking {
        val run = Run()
        run.record(1000)
        File(run.recordings.dir, "kept").mkdirs()
        File(run.recordings.dir, "kept/x").writeText("x")
        assertFalse(run.forget())
        assertTrue("data.key" in left())
    }
}
