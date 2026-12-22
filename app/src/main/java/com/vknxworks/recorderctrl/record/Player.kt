package com.vknxworks.recorderctrl.record

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Handler
import android.os.Looper
import com.vknxworks.recorderctrl.data.Recording
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

data class PlayState(
    val id: Long? = null,
    val playing: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1f,
)

/** Plays one recording at a time, from the app's private storage. Pauses when another app takes the audio. */
object Player {
    private var mp: MediaPlayer? = null
    private var focus: AudioFocusRequest? = null
    private var am: AudioManager? = null
    private val handler = Handler(Looper.getMainLooper())
    /** For the playback notification: the app's context and the loaded recording's name. */
    private var appContext: Context? = null
    private var title = ""
    private val _state = MutableStateFlow(PlayState())
    val state: StateFlow<PlayState> = _state

    /** How often the position is read while a screen shows it. Android's own media controls count by themselves. */
    const val TICK_MS = 250L

    /**
     * Reads the position for the screens that show it: four times a second, and only while one of them is on
     * screen. With the app in the background or the screen off nothing ticks; playback carries on by itself.
     */
    private val ticker = object : Runnable {
        override fun run() {
            val p = mp ?: return
            if (_state.subscriptionCount.value == 0) return
            runCatching { _state.value = _state.value.copy(positionMs = p.currentPosition.toLong()) }
            if (_state.value.playing) handler.postDelayed(this, TICK_MS)
        }
    }

    init {
        // A screen started showing the player again: carry on reading the position.
        MainScope().launch {
            _state.subscriptionCount.map { it > 0 }.distinctUntilChanged().collect { watched ->
                handler.removeCallbacks(ticker)
                if (watched && _state.value.playing) handler.post(ticker)
            }
        }
    }

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) pause()
    }

    /** Plays [r] from the start, or toggles it when it's already loaded. */
    fun toggle(context: Context, r: Recording, file: File) {
        if (_state.value.id == r.id && mp != null) {
            if (_state.value.playing) pause() else resume(context)
            return
        }
        stop()
        val p = MediaPlayer()
        try {
            p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            p.setDataSource(file.absolutePath)
            p.prepare()
        } catch (e: Exception) {
            runCatching { p.release() }
            return
        }
        p.setOnCompletionListener {
            _state.value = _state.value.copy(playing = false, positionMs = 0L)
            runCatching { it.seekTo(0) }
            abandonFocus()
            publish()
        }
        mp = p
        appContext = context.applicationContext
        title = r.name
        _state.value = PlayState(r.id, false, 0L, p.duration.toLong().coerceAtLeast(0), _state.value.speed)
        resume(context)
        publish()
    }

    /** Plays [r] from [ms] (a tapped transcript line): loads it first when another recording is loaded. */
    fun playFrom(context: Context, r: Recording, file: File, ms: Long) {
        if (_state.value.id != r.id || mp == null) toggle(context, r, file)
        if (_state.value.id != r.id) return
        seek(ms)
        if (!_state.value.playing) resume(context)
    }

    private fun resume(context: Context) {
        val p = mp ?: return
        if (RecorderService.state.value.active) return
        val manager = context.applicationContext.getSystemService(AudioManager::class.java)
        am = manager
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setOnAudioFocusChangeListener(focusListener, handler)
            .build()
        focus = req
        if (manager?.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_FAILED) return
        runCatching {
            p.playbackParams = PlaybackParams().setSpeed(_state.value.speed)
            p.start()
        }.onFailure { return }
        _state.value = _state.value.copy(playing = true)
        handler.removeCallbacks(ticker)
        handler.post(ticker)
        publish()
    }

    /** Carries on with the loaded recording (from the playback notification). */
    fun resumeLoaded(context: Context) {
        if (mp != null) resume(context)
    }

    /** Moves [deltaMs] forward (or back, when negative) in the loaded recording. */
    fun skip(deltaMs: Long) {
        val p = mp ?: return
        val now = runCatching { p.currentPosition.toLong() }.getOrDefault(_state.value.positionMs)
        seek((now + deltaMs).coerceIn(0, _state.value.durationMs))
    }

    /** "Name in the media controls" or the app lock changed: the controls of a loaded recording follow at once. */
    fun refreshControls() {
        if (_state.value.id != null) publish()
    }

    private fun publish() {
        val ctx = appContext ?: return
        PlaybackControls.publish(ctx, _state.value, title)
    }

    fun pause() {
        val p = mp ?: return
        runCatching { if (p.isPlaying) p.pause() }
        _state.value = _state.value.copy(playing = false, positionMs = runCatching { p.currentPosition.toLong() }.getOrDefault(_state.value.positionMs))
        abandonFocus()
        publish()
    }

    fun seek(ms: Long) {
        val p = mp ?: return
        runCatching { p.seekTo(ms.coerceIn(0, _state.value.durationMs).toInt()) }
        _state.value = _state.value.copy(positionMs = ms)
        publish()
    }

    fun setSpeed(speed: Float) {
        _state.value = _state.value.copy(speed = speed)
        val p = mp ?: return
        if (_state.value.playing) runCatching { p.playbackParams = PlaybackParams().setSpeed(speed) }
        publish()
    }

    fun stop() {
        handler.removeCallbacks(ticker)
        mp?.let { runCatching { it.stop() }; runCatching { it.release() } }
        mp = null
        _state.value = PlayState(speed = _state.value.speed)
        abandonFocus()
        appContext?.let { PlaybackControls.clear(it) }
    }

    /** Stops if [id] is the recording that's loaded (it was deleted). */
    fun forget(id: Long) {
        if (_state.value.id == id) stop()
    }

    private fun abandonFocus() {
        focus?.let { f -> am?.abandonAudioFocusRequest(f) }
        focus = null
    }
}
