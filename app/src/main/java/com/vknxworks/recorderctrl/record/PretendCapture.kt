package com.vknxworks.recorderctrl.record

import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.sin

/**
 * For tests, never in a release: a recording of a made-up sound (a tone that gets louder and softer) as a lossless
 * file. The microphone isn't opened.
 */
class PretendCapture(out: File) : Capture {
    private val file = RandomAccessFile(out, "rw")
    private val peak = AtomicInteger(0)
    @Volatile private var paused = false
    @Volatile private var running = true
    private var dataBytes = 0L
    private val thread = Thread({ loop() }, "RecorderCtrl-pretend")

    init {
        file.setLength(0)
        file.write(WavFormat.header(RATE, 1, 0))
        thread.start()
    }

    private fun loop() {
        // One second of a 440 Hz tone, ready-made in 20 pieces of 50 ms that differ in loudness.
        val pieces = Array(PIECES) { p ->
            val loud = 1_000 + 24_000 * ((p * 7) % PIECES) / PIECES
            val bytes = ByteArray(RATE / PIECES * 2)
            for (i in 0 until RATE / PIECES) {
                val v = (loud * sin(2 * PI * 440 * i / RATE)).toInt()
                bytes[2 * i] = (v and 0xFF).toByte()
                bytes[2 * i + 1] = ((v shr 8) and 0xFF).toByte()
            }
            loud to bytes
        }
        var n = 0
        while (running) {
            Thread.sleep(1000L / PIECES)
            if (paused) continue
            val (loud, bytes) = pieces[n++ % PIECES]
            peak.accumulateAndGet(loud) { a, b -> maxOf(a, b) }
            file.write(bytes)
            dataBytes += bytes.size
        }
    }

    override fun maxAmplitude(): Int = peak.getAndSet(0)

    override fun pause(): Boolean {
        paused = true
        return true
    }

    override fun resume(): Boolean {
        paused = false
        return true
    }

    override fun stop(): Boolean {
        running = false
        thread.join(2_000)
        return runCatching {
            file.seek(0)
            file.write(WavFormat.header(RATE, 1, dataBytes))
        }.isSuccess && dataBytes > 0
    }

    override fun release() {
        running = false
        thread.join(2_000)
        runCatching { file.close() }
    }

    private companion object {
        const val RATE = 48_000
        const val PIECES = 20
    }
}
