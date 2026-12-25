package com.vknxworks.recorderctrl.record

import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs

/** One running recording, whatever records it. */
interface Capture {
    /** The loudest moment since the last call, 0..32767. */
    fun maxAmplitude(): Int
    fun pause(): Boolean
    fun resume(): Boolean

    /** Stops and finishes the file. False when nothing usable was recorded. */
    fun stop(): Boolean
    fun release()
}

/** AAC or Opus through Android's MediaRecorder (the recording was made this way before the lossless option). */
class MediaCapture(private val r: MediaRecorder) : Capture {
    override fun maxAmplitude(): Int = runCatching { r.maxAmplitude }.getOrDefault(0)
    override fun pause(): Boolean = runCatching { r.pause() }.isSuccess
    override fun resume(): Boolean = runCatching { r.resume() }.isSuccess
    override fun stop(): Boolean = runCatching { r.stop() }.isSuccess
    override fun release() {
        runCatching { r.release() }
    }
}

/** Where the sound comes from: Android's AudioRecord, or made up in a test. */
interface PcmSource {
    /** How many samples can be waiting to be read at most. */
    val capacity: Int
    fun start()

    /** Records nothing any more; what is waiting can still be read. */
    fun stop()

    /** Samples read into [buf]: 0 for none now, below 0 for an error. With [wait] it waits until [buf] is full or the source stops. */
    fun read(buf: ShortArray, wait: Boolean): Int
    fun release()
}

/** The file being written. */
open class WavFile(out: File, private val rate: Int, private val channels: Int) {
    private val file = RandomAccessFile(out, "rw")

    fun begin() {
        file.setLength(0)
        file.write(WavFormat.header(rate, channels, 0))
    }

    open fun write(bytes: ByteArray, n: Int) = file.write(bytes, 0, n)

    /** Writes the sizes into the header and goes back to the end. */
    fun header(dataBytes: Long) {
        val end = file.filePointer
        file.seek(0)
        file.write(WavFormat.header(rate, channels, dataBytes))
        file.seek(end)
    }

    fun sync() = file.fd.sync()
    fun close() = file.close()
}

/**
 * Lossless: 16-bit PCM from AudioRecord, written straight into a WAV file. The header's sizes are brought up to
 * date every couple of seconds, so a recording cut off by a crash or power loss still plays (and [WavFormat.repair]
 * fixes the rest when the app starts again). Only its own thread writes; [onError] is called on that thread when the
 * file can't be written any more (storage full) or the 4 GiB WAV limit is near.
 *
 * The microphone's buffer still holds sound when it stops. That is written too, at each pause and at the end.
 */
class WavCapture(
    private val source: PcmSource,
    private val file: WavFile,
    rate: Int,
    channels: Int,
    /** How long [stop] waits for the last sound to be written, so that a storage that hangs doesn't hang the app. */
    private val stopLimitMs: Long = 3_000,
    /** How long [resume] waits for the sound from before the pause: starting the microphone again empties its buffer. */
    private val resumeLimitMs: Long = 1_000,
    private val onError: () -> Unit,
) : Capture {
    private val peak = AtomicInteger(0)
    private val buf = ShortArray(rate * channels / 10) // 100 ms
    private val bytes = ByteArray(buf.size * 2)
    private val lock = Object()

    // All of these are only touched with [lock] held.
    private var running = true
    private var paused = false
    /** The source was told to stop: that it gives nothing or an error then is no fault. */
    private var stopping = false
    /** Counts the pauses; [emptied] is the last one of which the rest was written. */
    private var pauses = 0
    private var emptied = 0

    // Only the thread touches these until it has ended.
    private var dataBytes = 0L
    private var lastHeader = 0L
    private var broken = false
    @Volatile private var finished = false

    private val thread = Thread({ run() }, "RecorderCtrl-wav").apply { priority = Thread.MAX_PRIORITY }

    fun start() {
        file.begin()
        source.start()
        lastHeader = System.currentTimeMillis()
        thread.start()
    }

    private fun run() {
        try {
            loop()
            // Also after an error: the header then tells what was written.
            file.header(dataBytes)
            file.sync()
            finished = true
        } catch (_: Exception) {
            // [stop] says that it didn't end well; the file is repaired and kept.
            fail()
        }
    }

    private fun loop() {
        while (!broken) {
            val pause = synchronized(lock) {
                if (paused && running && emptied == pauses) {
                    lock.wait(200)
                    return@synchronized -1
                }
                if (!running) {
                    if (paused && emptied == pauses) return
                    return@synchronized -2
                }
                if (paused) pauses else 0
            }
            when {
                pause == -1 -> Unit
                pause == -2 -> return drain()
                pause > 0 -> {
                    drain()
                    synchronized(lock) {
                        emptied = pause
                        lock.notifyAll()
                    }
                }
                else -> {
                    val n = source.read(buf, wait = true)
                    if (n > 0) write(n) else {
                        if (n < 0 && !synchronized(lock) { stopping }) fail()
                        synchronized(lock) { if (running && !paused) lock.wait(10) }
                    }
                }
            }
        }
    }

    /** What the source still holds after it stopped. Never more than fits in it, also when it keeps giving. */
    private fun drain() {
        var left = source.capacity
        while (left > 0 && !broken) {
            val n = source.read(buf, wait = false)
            if (n <= 0) return
            write(n)
            left -= n
        }
    }

    private fun write(n: Int) {
        if (broken) return
        var max = 0
        for (i in 0 until n) {
            val v = buf[i].toInt()
            bytes[2 * i] = (v and 0xFF).toByte()
            bytes[2 * i + 1] = ((v shr 8) and 0xFF).toByte()
            max = maxOf(max, abs(v))
        }
        peak.accumulateAndGet(max) { a, b -> maxOf(a, b) }
        try {
            file.write(bytes, n * 2)
            dataBytes += n * 2
            val now = System.currentTimeMillis()
            if (now - lastHeader > 2_000) {
                lastHeader = now
                file.header(dataBytes)
            }
        } catch (_: Exception) {
            broken = true
        }
        if (dataBytes >= WavFormat.MAX_DATA_BYTES) broken = true
        if (broken) fail()
    }

    private var failed = false

    /** Once [stop] was called its answer tells, and nobody has to stop it any more. */
    private fun fail() {
        if (failed || !synchronized(lock) { running }) return
        failed = true
        onError()
    }

    override fun maxAmplitude(): Int = peak.getAndSet(0)

    override fun pause(): Boolean {
        synchronized(lock) {
            if (paused) return true
            stopping = true
        }
        runCatching { source.stop() }
        // Only now, so that nothing arrives any more once the rest is being read.
        synchronized(lock) {
            pauses++
            paused = true
            lock.notifyAll()
        }
        return true
    }

    override fun resume(): Boolean {
        synchronized(lock) {
            if (!paused) return true
            val until = System.nanoTime() + resumeLimitMs * 1_000_000
            while (emptied != pauses && thread.isAlive) {
                val ms = (until - System.nanoTime()) / 1_000_000
                if (ms <= 0) break
                lock.wait(ms)
            }
        }
        val ok = runCatching { source.start() }.isSuccess
        if (ok) synchronized(lock) {
            stopping = false
            paused = false
            lock.notifyAll()
        }
        return ok
    }

    /** False when nothing was recorded, or when the file isn't finished: it is there then, with everything written so far. */
    override fun stop(): Boolean {
        synchronized(lock) { stopping = true }
        runCatching { source.stop() }
        synchronized(lock) {
            running = false
            lock.notifyAll()
        }
        runCatching { thread.join(stopLimitMs) }
        return !thread.isAlive && finished && dataBytes > 0
    }

    override fun release() {
        synchronized(lock) {
            running = false
            lock.notifyAll()
        }
        runCatching { source.release() }
        runCatching { file.close() }
    }

    companion object {
        /**
         * Starts a lossless recording into [out]. Throws when the microphone or the file can't be opened.
         * [device]: the microphone to use, or null for the phone's choice. [onError] is called on the main thread.
         */
        fun start(out: File, source: Int, rate: Int, channels: Int, device: AudioDeviceInfo?, onError: () -> Unit): WavCapture {
            val mic = Microphone.open(source, rate, channels, device)
            val file = try {
                WavFile(out, rate, channels)
            } catch (e: Exception) {
                mic.release()
                throw e
            }
            val main = Handler(Looper.getMainLooper())
            val c = WavCapture(mic, file, rate, channels) { main.post(onError) }
            try {
                c.start()
            } catch (e: Exception) {
                c.release()
                throw e
            }
            return c
        }
    }
}

private class Microphone(private val record: AudioRecord, override val capacity: Int) : PcmSource {
    override fun start() = record.startRecording()
    override fun stop() = record.stop()
    override fun read(buf: ShortArray, wait: Boolean): Int =
        record.read(buf, 0, buf.size, if (wait) AudioRecord.READ_BLOCKING else AudioRecord.READ_NON_BLOCKING)
    override fun release() = record.release()

    companion object {
        @android.annotation.SuppressLint("MissingPermission") // Only started after RECORD_AUDIO was granted.
        fun open(source: Int, rate: Int, channels: Int, device: AudioDeviceInfo?): Microphone {
            val mask = if (channels == 2) AudioFormat.CHANNEL_IN_STEREO else AudioFormat.CHANNEL_IN_MONO
            val min = AudioRecord.getMinBufferSize(rate, mask, AudioFormat.ENCODING_PCM_16BIT)
            if (min <= 0) throw IllegalStateException("Unsupported format")
            val record = AudioRecord.Builder()
                .setAudioSource(source)
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(mask).build())
                .setBufferSizeInBytes(maxOf(min * 4, rate * channels * 2 / 2))
                .build()
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release()
                throw IllegalStateException("AudioRecord not ready")
            }
            if (device != null) record.setPreferredDevice(device)
            return Microphone(record, record.bufferSizeInFrames * channels)
        }
    }
}
