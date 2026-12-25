package com.vknxworks.recorderctrl.record

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger

/** Every sample the microphone gave is in the file, and stopping always comes to an end. */
class WavCaptureTest {
    private val rate = 8_000
    private val out = File(Files.createTempDirectory("wav").toFile(), "rec.wav")

    /** Counts 1, 2, 3 ... as Android's AudioRecord does it: what isn't read stays until the next start, which empties it. */
    private class Mic(override val capacity: Int = 4_000) : PcmSource {
        private var next = 0
        private var waiting = ArrayDeque<Short>()
        private var on = false
        var lost = 0
        @Volatile var error = false
        @Volatile var neverDry = false
        val reads = AtomicInteger()
        val given = ArrayList<Short>()

        @Synchronized fun say(n: Int) = repeat(n) {
            check(on && waiting.size < capacity)
            val v = (++next % 30_000).toShort()
            waiting += v
            given += v
            (this as Object).notifyAll()
        }

        @Synchronized override fun start() { lost += waiting.size; waiting.clear(); on = true }
        @Synchronized override fun stop() { on = false; (this as Object).notifyAll() }
        @Synchronized override fun read(buf: ShortArray, wait: Boolean): Int {
            reads.incrementAndGet()
            if (neverDry) { buf.fill(1); return buf.size }
            if (wait) while (on && !error && waiting.size < buf.size) (this as Object).wait(50)
            if (error) return -3
            val n = minOf(buf.size, waiting.size)
            repeat(n) { buf[it] = waiting.removeFirst() }
            return n
        }
        override fun release() = Unit
    }

    private fun capture(mic: PcmSource, file: WavFile = WavFile(out, rate, 1), limit: Long = 3_000, onError: () -> Unit = { error("error said") }) =
        WavCapture(mic, file, rate, 1, stopLimitMs = limit, onError = onError)

    /** The samples in the file, after checking that its header tells their number and that nothing follows them. */
    private fun samples(): List<Short> {
        val b = out.readBytes()
        val l = WavFormat.layout(b.copyOf(44), b.size.toLong())!!
        assertEquals(b.size - 44L, l.dataBytes)
        assertEquals("size in the header", b.size - 44, java.nio.ByteBuffer.wrap(b, 40, 4).order(java.nio.ByteOrder.LITTLE_ENDIAN).int)
        assertEquals("size of the whole", b.size - 8, java.nio.ByteBuffer.wrap(b, 4, 4).order(java.nio.ByteOrder.LITTLE_ENDIAN).int)
        assertEquals(rate, l.rate)
        val s = java.nio.ByteBuffer.wrap(b, 44, b.size - 44).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        return List(s.remaining()) { s.get() }
    }

    @Test fun theEndIsThereWhenStopped() {
        val mic = Mic()
        val c = capture(mic).apply { start() }
        mic.say(2_050) // two blocks of 100 ms and a half
        assertTrue(c.stop())
        c.release()
        assertEquals(mic.given, samples())
        assertEquals(2_050, samples().size)
    }

    @Test fun nothingIsLostAtPausesAndWhenStoppedWhilePaused() {
        val mic = Mic()
        val c = capture(mic).apply { start() }
        for (n in listOf(1_203, 77, 3_999)) {
            mic.say(n)
            assertTrue(c.pause())
            assertTrue(c.pause())
            assertTrue(c.resume())
        }
        mic.say(431)
        c.pause()
        assertTrue(c.stop())
        c.release()
        assertEquals(0, mic.lost)
        assertEquals(mic.given, samples())
    }

    @Test fun stoppedRightAfterPauseAndResume() = repeat(50) {
        val mic = Mic()
        val c = capture(mic).apply { start() }
        mic.say(500); c.pause(); c.resume(); mic.say(3); c.pause(); c.resume(); c.pause()
        assertTrue(c.stop())
        c.release()
        assertEquals(mic.given, samples())
    }

    @Test fun aSlowStorageStillGetsEverything() {
        val mic = Mic()
        val slow = object : WavFile(out, rate, 1) { override fun write(bytes: ByteArray, n: Int) { Thread.sleep(60); super.write(bytes, n) } }
        val c = capture(mic, slow).apply { start() }
        mic.say(3_900); c.pause(); c.resume()
        mic.say(3_900)
        assertTrue(c.stop())
        c.release()
        assertEquals(mic.given, samples())
    }

    @Test fun aStorageThatHangsDoesntHangStopping() {
        val mic = Mic()
        val go = CountDownLatch(1)
        val writes = AtomicInteger()
        val stuck = object : WavFile(out, rate, 1) {
            override fun write(bytes: ByteArray, n: Int) { if (writes.incrementAndGet() == 2) go.await(); super.write(bytes, n) }
        }
        val c = capture(mic, stuck, limit = 200).apply { start() }
        mic.say(1_600)
        val t = System.nanoTime()
        assertFalse("not finished", c.stop())
        c.release()
        assertTrue((System.nanoTime() - t) / 1_000_000 < 1_500)
        // What the service does then: the first block is kept.
        assertTrue(WavFormat.repair(out))
        assertEquals(mic.given.take(800), samples())
        go.countDown()
    }

    @Test fun aSourceThatNeverRunsDryEndsAtItsSize() {
        val mic = Mic().apply { neverDry = true }
        val c = capture(mic).apply { start() }
        c.pause()
        Thread.sleep(300)
        val n = mic.reads.get()
        Thread.sleep(300)
        assertEquals("no more after the pause", n, mic.reads.get())
        assertTrue(c.stop())
        c.release()
        assertTrue(samples().isNotEmpty())
    }

    @Test fun anErrorIsSaidOnceAndTheRestIsKept() {
        val mic = Mic()
        val said = AtomicInteger()
        val c = capture(mic) { said.incrementAndGet() }.apply { start() }
        mic.say(800)
        while (out.length() < 44 + 1_600) Thread.sleep(5)
        mic.error = true
        mic.say(800)
        while (said.get() == 0) Thread.sleep(5)
        Thread.sleep(100)
        assertEquals(1, said.get())
        assertTrue(c.stop())
        c.release()
        assertEquals(mic.given.take(800), samples())
    }

    @Test fun anErrorBecauseItStoppedIsNoFault() {
        val mic = Mic()
        val c = capture(mic).apply { start() }
        mic.say(800)
        while (out.length() < 44 + 1_600) Thread.sleep(5)
        mic.stop()
        c.pause()
        mic.error = true
        assertTrue(c.stop())
        c.release()
        assertEquals(800, samples().size)
    }

    @Test fun aFullStorageIsSaidAndKeepsWhatWasWritten() {
        val mic = Mic()
        val said = CountDownLatch(1)
        val writes = AtomicInteger()
        val full = object : WavFile(out, rate, 1) {
            override fun write(bytes: ByteArray, n: Int) = if (writes.incrementAndGet() == 2) throw java.io.IOException("full") else super.write(bytes, n)
        }
        val c = capture(mic, full) { said.countDown() }.apply { start() }
        mic.say(1_600)
        assertTrue(said.await(5, java.util.concurrent.TimeUnit.SECONDS))
        assertTrue(c.stop())
        c.release()
        assertEquals(mic.given.take(800), samples())
    }

    @Test fun nothingRecorded() {
        val c = capture(Mic()).apply { start() }
        assertFalse(c.stop())
        c.release()
    }

    /** Cut off by an empty battery: the header is behind, the sound is in the file. */
    @Test fun aRepairKeepsWhatTheHeaderDoesntKnow() {
        out.writeBytes(WavFormat.header(rate, 1, 200) + ByteArray(1_001) { 5 })
        assertTrue(WavFormat.repair(out))
        assertEquals(1_000L, WavFormat.layout(out.readBytes().copyOf(44), out.length())!!.dataBytes)
    }
}
